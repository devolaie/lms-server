package ovh.devolaie.lms.api.admin.users.service;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.UserRecord;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import ovh.devolaie.lms.database.dto.request.CreateUserRequest;
import ovh.devolaie.lms.database.dto.request.UpdateUserRequest;
import ovh.devolaie.lms.database.dto.response.BulkUserResult;
import ovh.devolaie.lms.database.dto.response.UserResponse;
import ovh.devolaie.lms.database.entity.User;
import ovh.devolaie.lms.database.enums.UserRole;
import ovh.devolaie.lms.database.repository.UserRepository;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Profile("!repoTest & (userTest | default)")
@RequiredArgsConstructor
@Slf4j
public class UserService {
    private final FirebaseAuth firebaseAuth;
    private final UserRepository userRepository;

    @Transactional
    public UserResponse createUser(CreateUserRequest request) throws FirebaseAuthException {
        List<String> validatedRoles = validateAndConvertRoles(request.getRoles());

        UserRecord.CreateRequest firebaseRequest = new UserRecord.CreateRequest()
                .setEmail(request.getEmail())
                .setPassword(request.getPassword());

        UserRecord firebaseUser = firebaseAuth.createUser(firebaseRequest);

        try {
            setUserRoles(firebaseUser.getUid(), validatedRoles);

            User localUser = User.builder()
                    .uid(firebaseUser.getUid())
                    .firstName(request.getFirstName())
                    .lastName(request.getLastName())
                    .build();

            userRepository.save(localUser);
            log.info("User created successfully: {}", firebaseUser.getEmail());

            return UserResponse.from(firebaseUser, localUser);
        } catch (Exception e) {
            firebaseAuth.deleteUser(firebaseUser.getUid());
            throw e;
        }
    }

    @Transactional(readOnly = true)
    public UserResponse getUserByEmail(String email) throws FirebaseAuthException {
        UserRecord firebaseUser = firebaseAuth.getUserByEmail(email);
        User localUser = userRepository.findByUid(firebaseUser.getUid())
                .orElseThrow(() -> new IllegalStateException(
                        "User exists in Firebase but not in local database: " + firebaseUser.getUid()
                ));

        return UserResponse.from(firebaseUser, localUser);
    }

    public UserResponse updateUser(UpdateUserRequest request) throws FirebaseAuthException {
        UserRecord.UpdateRequest firebaseRequest = new UserRecord.UpdateRequest(request.getUid());

        if (request.getEmail() != null && !request.getEmail().isBlank()) {
            firebaseRequest.setEmail(request.getEmail());
        }

        UserRecord firebaseUser = firebaseAuth.updateUser(firebaseRequest);

        if (request.getRoles() != null && !request.getRoles().isEmpty()) {
            List<String> validatedRoles = validateAndConvertRoles(request.getRoles());
            setUserRoles(request.getUid(), validatedRoles);
        }

        User localUser = userRepository.findByUid(firebaseUser.getUid())
                .orElseThrow(() -> new IllegalStateException(
                        "User exists in Firebase but not in local database: " + firebaseUser.getUid()
                ));

        if (request.getFirstName() != null && !request.getFirstName().isBlank()) {
            localUser.setFirstName(request.getFirstName());
        }

        if (request.getLastName() != null && !request.getLastName().isBlank()) {
            localUser.setLastName(request.getLastName());
        }

        userRepository.save(localUser);
        log.info("User updated successfully: {}", request.getUid());

        return UserResponse.from(firebaseUser, localUser);
    }

    @Transactional
    public void deleteUser(String uid) throws FirebaseAuthException {
        firebaseAuth.deleteUser(uid);
        userRepository.deleteById(uid);
        log.info("User deleted successfully: {}", uid);
    }

    @Transactional
    public BulkUserResult importUsersFromCsv(MultipartFile file) {
        int successCount = 0;
        List<String> failures = new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            int lineNumber = 0;

            while ((line = reader.readLine()) != null) {
                lineNumber++;

                if (line.trim().isEmpty()) continue;

                String[] parts = line.split(",");
                if (parts.length != 5) {
                    failures.add(String.format("Line %d: Expected 5 fields, got %d", lineNumber, parts.length));
                    continue;
                }

                String email = parts[0].trim();
                String password = parts[1].trim();
                String firstName = parts[2].trim();
                String lastName = parts[3].trim();
                String role = parts[4].trim();

                try {
                    CreateUserRequest request = CreateUserRequest.builder()
                            .email(email)
                            .password(password)
                            .firstName(firstName)
                            .lastName(lastName)
                            .roles(List.of(role))
                            .build();

                    createUser(request);
                    successCount++;
                } catch (Exception e) {
                    failures.add(String.format("Line %d (%s): %s", lineNumber, email, e.getMessage()));
                    log.warn("Failed to create user from CSV line {}: {}", lineNumber, e.getMessage());
                }
            }
        } catch (Exception e) {
            failures.add("Failed to read file: " + e.getMessage());
            log.error("Failed to process CSV file", e);
        }

        log.info("Bulk import completed: {} successful, {} failed", successCount, failures.size());
        return new BulkUserResult(successCount, failures);
    }

    private List<String> validateAndConvertRoles(List<String> roles) {
        if (roles == null || roles.isEmpty()) {
            return List.of(UserRole.USER.getAuthority());
        }

        return roles.stream()
                .map(role -> {
                    try {
                        return UserRole.fromAuthority(role).getAuthority();
                    } catch (IllegalArgumentException e) {
                        throw new IllegalArgumentException("Invalid role: " + role + ". Valid roles are: ROLE_USER, ROLE_ADMIN, ROLE_INSTRUCTOR");
                    }
                }).toList();
    }

    private void setUserRoles(String uid, List<String> roles) throws FirebaseAuthException {
        Map<String, Object> claims = new HashMap<>();
        claims.put("roles", roles);
        firebaseAuth.setCustomUserClaims(uid, claims);
    }
}
