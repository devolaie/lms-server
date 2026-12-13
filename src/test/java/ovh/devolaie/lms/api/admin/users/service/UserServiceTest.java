package ovh.devolaie.lms.api.admin.users.service;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.UserRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import ovh.devolaie.lms.database.dto.request.CreateUserRequest;
import ovh.devolaie.lms.database.dto.request.UpdateUserRequest;
import ovh.devolaie.lms.database.dto.response.BulkUserResult;
import ovh.devolaie.lms.database.dto.response.UserResponse;
import ovh.devolaie.lms.database.entity.User;
import ovh.devolaie.lms.database.repository.UserRepository;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class UserServiceTest {
    @Mock
    private FirebaseAuth firebaseAuth;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserService userService;

    private UserRecord mockFirebaseUser;
    private User mockLocalUser;

    @BeforeEach
    void setup() {
        mockFirebaseUser = mock(UserRecord.class);

        mockLocalUser = User.builder()
                .uid("test-uid-123")
                .firstName("John")
                .lastName("Smith")
                .build();
    }

    @Test
    void createUser_WithValidData_Success() throws FirebaseAuthException {
        CreateUserRequest request = CreateUserRequest.builder()
                .email("test@example.com")
                .password("password123")
                .firstName("John")
                .lastName("Smith")
                .roles(List.of("ROLE_USER"))
                .build();

        when(mockFirebaseUser.getUid()).thenReturn("test-uid-123");
        when(mockFirebaseUser.getEmail()).thenReturn("test@example.com");
        when(mockFirebaseUser.getCustomClaims()).thenReturn(
                Map.of("roles", List.of("ROLE_USER"))
        );

        when(firebaseAuth.createUser(any(UserRecord.CreateRequest.class))).thenReturn(mockFirebaseUser);
        when(userRepository.save(any(User.class))).thenReturn(mockLocalUser);

        UserResponse response = userService.createUser(request);

        assertThat(response).isNotNull();
        assertThat(response.getUid()).isEqualTo("test-uid-123");
        assertThat(response.getEmail()).isEqualTo("test@example.com");
        assertThat(response.getFirstName()).isEqualTo("John");
        assertThat(response.getLastName()).isEqualTo("Smith");
        assertThat(response.getRoles()).contains("ROLE_USER");

        verify(firebaseAuth).createUser(any(UserRecord.CreateRequest.class));
        verify(firebaseAuth).setCustomUserClaims(eq("test-uid-123"), any(Map.class));
        verify(userRepository).save(any(User.class));
    }

    @Test
    void createUser_WithNullRoles_UsesDefaultRole() throws FirebaseAuthException {
        CreateUserRequest request = CreateUserRequest.builder()
                .email("test@example.com")
                .password("password123")
                .firstName("John")
                .lastName("Smith")
                .roles(null)
                .build();

        when(mockFirebaseUser.getUid()).thenReturn("test-uid-123");
        when(mockFirebaseUser.getEmail()).thenReturn("test@example.com");
        when(mockFirebaseUser.getCustomClaims()).thenReturn(
                Map.of("roles", List.of("ROLE_USER"))
        );

        when(firebaseAuth.createUser(any(UserRecord.CreateRequest.class))).thenReturn(mockFirebaseUser);
        when(userRepository.save(any(User.class))).thenReturn(mockLocalUser);

        UserResponse response = userService.createUser(request);

        verify(firebaseAuth).setCustomUserClaims(eq("test-uid-123"), argThat(claims -> {
            @SuppressWarnings("unchecked")
            List<String> roles = (List<String>) claims.get("roles");
            return roles.contains("ROLE_USER");
        }));
    }

    @Test
    void createUser_WithInvalidRole_ThrowsException() {
        CreateUserRequest request = CreateUserRequest.builder()
                .email("test@example.com")
                .password("password123")
                .firstName("John")
                .lastName("Smith")
                .roles(List.of("INVALID_ROLE"))
                .build();

        assertThatThrownBy(() -> userService.createUser(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid role");

        verifyNoInteractions(firebaseAuth);
        verifyNoInteractions(userRepository);
    }

    @Test
    void getUserByEmail_WhenUserExists_ReturnsUser() throws FirebaseAuthException {
        when(mockFirebaseUser.getUid()).thenReturn("test-uid-123");
        when(mockFirebaseUser.getEmail()).thenReturn("test@example.com");
        when(mockFirebaseUser.getCustomClaims()).thenReturn(
                Map.of("roles", List.of("ROLE_USER"))
        );

        when(firebaseAuth.getUserByEmail("test@example.com")).thenReturn(mockFirebaseUser);
        when(userRepository.findByUid("test-uid-123")).thenReturn(Optional.of(mockLocalUser));

        UserResponse response = userService.getUserByEmail("test@example.com");

        assertThat(response).isNotNull();
        assertThat(response.getUid()).isEqualTo("test-uid-123");
        assertThat(response.getEmail()).isEqualTo("test@example.com");
        assertThat(response.getFirstName()).isEqualTo("John");
        assertThat(response.getLastName()).isEqualTo("Smith");

        verify(firebaseAuth).getUserByEmail("test@example.com");
        verify(userRepository).findByUid("test-uid-123");
    }

    @Test
    void getUserByEmail_WhenLocalUserNotFound_ThrowsException() throws FirebaseAuthException {
        when(mockFirebaseUser.getUid()).thenReturn("test-uid-123");

        when(firebaseAuth.getUserByEmail("test@example.com")).thenReturn(mockFirebaseUser);
        when(userRepository.findByUid("test-uid-123")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getUserByEmail("test@example.com"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not in local database");
    }

    @Test
    void updateUser_WithAllFields_Success() throws FirebaseAuthException {
        when(mockFirebaseUser.getUid()).thenReturn("test-uid-123");
        when(mockFirebaseUser.getEmail()).thenReturn("test@example.com");
        when(mockFirebaseUser.getCustomClaims()).thenReturn(
                Map.of("roles", List.of("ROLE_USER"))
        );

        UpdateUserRequest request = new UpdateUserRequest();
        request.setUid("test-uid-123");
        request.setEmail("newemail@example.com");
        request.setFirstName("John");
        request.setLastName("Smith");
        request.setRoles(List.of("ROLE_ADMIN"));

        when(firebaseAuth.updateUser(any(UserRecord.UpdateRequest.class)))
                .thenReturn(mockFirebaseUser);
        when(userRepository.findByUid("test-uid-123")).thenReturn(Optional.of(mockLocalUser));
        when(userRepository.save(any(User.class))).thenReturn(mockLocalUser);

        UserResponse response = userService.updateUser(request);

        assertThat(response).isNotNull();

        verify(firebaseAuth).updateUser(any(UserRecord.UpdateRequest.class));
        verify(firebaseAuth).setCustomUserClaims(eq("test-uid-123"), any(Map.class));
        verify(userRepository).save(argThat(user ->
                user.getFirstName().equals("John") && user.getLastName().equals("Smith")));
    }

    @Test
    void updateUser_WithOnlyEmail_UpdatesOnlyEmail() throws FirebaseAuthException {
        UpdateUserRequest request = new UpdateUserRequest();
        request.setUid("test-uid-123");
        request.setEmail("newemail@example.com");

        when(mockFirebaseUser.getUid()).thenReturn("test-uid-123");
        when(mockFirebaseUser.getEmail()).thenReturn("test@example.com");
        when(mockFirebaseUser.getCustomClaims()).thenReturn(
                Map.of("roles", List.of("ROLE_USER"))
        );

        when(firebaseAuth.updateUser(any(UserRecord.UpdateRequest.class)))
                .thenReturn(mockFirebaseUser);
        when(userRepository.findByUid("test-uid-123")).thenReturn(Optional.of(mockLocalUser));
        when(userRepository.save(any(User.class))).thenReturn(mockLocalUser);

        userService.updateUser(request);

        verify(firebaseAuth).updateUser(any(UserRecord.UpdateRequest.class));
        verify(firebaseAuth, never()).setCustomUserClaims(anyString(), any(Map.class));
        verify(userRepository).save(argThat(user ->
                user.getFirstName().equals("John") && user.getLastName().equals("Smith")));
    }

    @Test
    void deleteUser_Success() throws FirebaseAuthException {
        userService.deleteUser("test-uid-123");

        verify(firebaseAuth).deleteUser("test-uid-123");
        verify(userRepository).deleteById("test-uid-123");
    }

    @Test
    void importUsersFromCsv_WithValidData_Success() {
        String csvContent = "user1@example.com,password1,John,Smith,ROLE_USER\n" +
                "user2@example.com,password2,Jane,Smith,ROLE_INSTRUCTOR\n";

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "users.csv",
                "text/csv",
                csvContent.getBytes(StandardCharsets.UTF_8)
        );

        when(mockFirebaseUser.getUid()).thenReturn("test-uid-123");
        when(mockFirebaseUser.getEmail()).thenReturn("test@example.com");
        when(mockFirebaseUser.getCustomClaims()).thenReturn(
                Map.of("roles", List.of("ROLE_USER"))
        );

        try {
            when(firebaseAuth.createUser(any(UserRecord.CreateRequest.class)))
                    .thenReturn(mockFirebaseUser);
            when(userRepository.save(any(User.class))).thenReturn(mockLocalUser);
        } catch (FirebaseAuthException e) {
            fail("Test setup failed");
        }

        BulkUserResult result = userService.importUsersFromCsv(file);

        assertThat(result.getSuccessCount()).isEqualTo(2);
        assertThat(result.getFailures()).isEmpty();
    }

    @Test
    void importUsersFromCsv_WithInvalidFormat_RecordFailures() {
        String csvContent = "user1@example.com,password1,John\n" +
                "user2@example.com,password2,Jane,Smith,ROLE_INSTRUCTOR\n";

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "users.csv",
                "text/csv",
                csvContent.getBytes(StandardCharsets.UTF_8)
        );

        when(mockFirebaseUser.getUid()).thenReturn("test-uid-123");
        when(mockFirebaseUser.getEmail()).thenReturn("test@example.com");
        when(mockFirebaseUser.getCustomClaims()).thenReturn(
                Map.of("roles", List.of("ROLE_USER"))
        );

        try {
            when(firebaseAuth.createUser(any(UserRecord.CreateRequest.class)))
                    .thenReturn(mockFirebaseUser);
            when(userRepository.save(any(User.class))).thenReturn(mockLocalUser);
        } catch (FirebaseAuthException e) {
            fail("Test setup failed");
        }

        BulkUserResult result = userService.importUsersFromCsv(file);

        assertThat(result.getSuccessCount()).isEqualTo(1);
        assertThat(result.getFailures()).hasSize(1);
        assertThat(result.getFailures().get(0)).contains("Line 1");
    }

    @Test
    void importUsersFromCsv_WithInvalidRole_RecordsFailure() {
        String csvContent = "user1@example.com,password1,John,Doe,INVALID_ROLE\n";

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "users.csv",
                "text/csv",
                csvContent.getBytes(StandardCharsets.UTF_8)
        );

        BulkUserResult result = userService.importUsersFromCsv(file);

        assertThat(result.getSuccessCount()).isEqualTo(0);
        assertThat(result.getFailures()).hasSize(1);
        assertThat(result.getFailures().get(0)).contains("Invalid role");
    }

    @Test
    void importUsersFromCsv_SkipsEmptyLines() {
        String csvContent = "user1@example.com,password1,John,Smith,ROLE_USER\n" +
                "\n" +
                "    \n" +
                "user2@example.com,password2,Jane,Smith,ROLE_USER\n";

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "users.csv",
                "text/csv",
                csvContent.getBytes(StandardCharsets.UTF_8)
        );

        when(mockFirebaseUser.getUid()).thenReturn("test-uid-123");
        when(mockFirebaseUser.getEmail()).thenReturn("test@example.com");
        when(mockFirebaseUser.getCustomClaims()).thenReturn(
                Map.of("roles", List.of("ROLE_USER"))
        );

        try {
            when(firebaseAuth.createUser(any(UserRecord.CreateRequest.class)))
                    .thenReturn(mockFirebaseUser);
            when(userRepository.save(any(User.class))).thenReturn(mockLocalUser);
        } catch (FirebaseAuthException e) {
            fail("Test setup failed");
        }

        BulkUserResult result = userService.importUsersFromCsv(file);

        assertThat(result.getSuccessCount()).isEqualTo(2);
        assertThat(result.getFailures()).isEmpty();
    }
}
