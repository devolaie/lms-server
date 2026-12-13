package ovh.devolaie.lms.api.admin.users;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.firebase.ErrorCode;
import com.google.firebase.auth.AuthErrorCode;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.UserRecord;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ovh.devolaie.lms.database.dto.request.CreateUserRequest;
import ovh.devolaie.lms.database.dto.request.UpdateUserRequest;
import ovh.devolaie.lms.database.entity.User;
import ovh.devolaie.lms.database.repository.UserRepository;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles({"test", "userTest"})
@TestPropertySource(
        locations = "classpath:application-test.properties"
)
@AutoConfigureMockMvc
public class UserIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @MockitoBean
    private FirebaseAuth firebaseAuth;

    private UserRecord mockFirebaseUser;

    @BeforeEach
    void setup() throws FirebaseAuthException {
        mockFirebaseUser = mock(UserRecord.class);
        when(mockFirebaseUser.getUid()).thenReturn("test-uid-123");
        when(mockFirebaseUser.getEmail()).thenReturn("test@example.com");
        when(mockFirebaseUser.getCustomClaims()).thenReturn(
                Map.of("roles", List.of("ROLE_USER"))
        );

        when(firebaseAuth.createUser(any(UserRecord.CreateRequest.class)))
                .thenReturn(mockFirebaseUser);
        doNothing().when(firebaseAuth).setCustomUserClaims(anyString(), any(Map.class));
    }

    @AfterEach
    void teardown() {
        userRepository.deleteAll();
    }

    // CREATE

    @Test
    void createUser_WithValidData_ReturnsCreatedAndSavesToDatabase() throws Exception {
        CreateUserRequest request = CreateUserRequest.builder()
                .email("newuser@example.com")
                .password("password123")
                .firstName("John")
                .lastName("Smith")
                .roles(List.of("ROLE_USER"))
                .build();

        mockMvc.perform(post("/api/v1/admin/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.uid").value("test-uid-123"))
                .andExpect(jsonPath("$.email").value("test@example.com"))
                .andExpect(jsonPath("$.firstName").value("John"))
                .andExpect(jsonPath("$.lastName").value("Smith"))
                .andExpect(jsonPath("$.roles[0]").value("ROLE_USER"));

        User savedUser = userRepository.findByUid("test-uid-123").orElseThrow();
        assertThat(savedUser.getFirstName()).isEqualTo("John");
        assertThat(savedUser.getLastName()).isEqualTo("Smith");
    }

    @Test
    void createUser_WithInvalidEmail_ReturnsBadRequest() throws Exception {
        CreateUserRequest request = CreateUserRequest.builder()
                .email("invalid-email")
                .password("password123")
                .firstName("John")
                .lastName("Smith")
                .build();

        mockMvc.perform(post("/api/v1/admin/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        assertThat(userRepository.count()).isZero();
    }

    @Test
    void createUser_WithMissingFields_ReturnsBadRequest() throws Exception {
        CreateUserRequest request = CreateUserRequest.builder()
                .email("test@example.com")
                .password("password123")
                .build();

        mockMvc.perform(post("/api/v1/admin/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        assertThat(userRepository.count()).isZero();
    }

    @Test
    void createUser_WirhtInvalidRole_ReturnsBadRequest() throws Exception {
        CreateUserRequest request = CreateUserRequest.builder()
                .email("newuser@example.com")
                .password("password123")
                .firstName("John")
                .lastName("Smith")
                .roles(List.of("INVALID_ROLE"))
                .build();

        mockMvc.perform(post("/api/v1/admin/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(containsString("Invalid role")));

        assertThat(userRepository.count()).isZero();
    }

    // GET

    @Test
    void getUserByEmail_WhenUserExists_ReturnsUser() throws Exception {
        User existingUser = User.builder()
                .uid("existing-uid")
                .firstName("John")
                .lastName("Smith")
                .build();
        userRepository.save(existingUser);

        UserRecord firebaseUser = mock(UserRecord.class);
        when(firebaseUser.getUid()).thenReturn("existing-uid");
        when(firebaseUser.getEmail()).thenReturn("existing@example.com");
        when(firebaseUser.getCustomClaims()).thenReturn(
                Map.of("roles", List.of("ROLE_INSTRUCTOR"))
        );
        when(firebaseAuth.getUserByEmail("existing@example.com"))
                .thenReturn(firebaseUser);

        mockMvc.perform(get("/api/v1/admin/users")
                        .param("email", "existing@example.com"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.uid").value("existing-uid"))
                .andExpect(jsonPath("$.email").value("existing@example.com"))
                .andExpect(jsonPath("$.firstName").value("John"))
                .andExpect(jsonPath("$.lastName").value("Smith"))
                .andExpect(jsonPath("$.roles[0]").value("ROLE_INSTRUCTOR"));
    }

    @Test
    void getUserByEmail_WhenUserDoesNotExist_ReturnsNotFound() throws Exception {
        when(firebaseAuth.getUserByEmail("nonexistent@example.com"))
                .thenThrow(new FirebaseAuthException(
                        ErrorCode.NOT_FOUND,
                        "User not found",
                        null,
                        null,
                        AuthErrorCode.USER_NOT_FOUND
                ));

        mockMvc.perform(get("/api/v1/admin/users")
                        .param("email", "nonexistent@example.com"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value(containsString("not found")));
    }


    // UPDATE

    @Test
    void updateUser_WithValidData_UpdatesBothFirebaseAndDatabase() throws Exception {
        User initialUser = User.builder()
                .uid("update-uid")
                .firstName("Old")
                .lastName("Name")
                .build();
        userRepository.save(initialUser);

        UpdateUserRequest request = new UpdateUserRequest();
        request.setUid("update-uid");
        request.setEmail("updated@example.com");
        request.setFirstName("New");
        request.setLastName("Name");
        request.setRoles(List.of("ROLE_ADMIN"));

        UserRecord updatedFirebaseUser = mock(UserRecord.class);
        when(updatedFirebaseUser.getUid()).thenReturn("update-uid");
        when(updatedFirebaseUser.getEmail()).thenReturn("updated@example.com");
        when(updatedFirebaseUser.getCustomClaims()).thenReturn(
                Map.of("roles", List.of("ROLE_ADMIN"))
        );
        when(firebaseAuth.updateUser(any(UserRecord.UpdateRequest.class)))
                .thenReturn(updatedFirebaseUser);

        mockMvc.perform(put("/api/v1/admin/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.uid").value("update-uid"))
                .andExpect(jsonPath("$.firstName").value("New"))
                .andExpect(jsonPath("$.lastName").value("Name"));

        User updatedUser = userRepository.findByUid("update-uid").orElseThrow();
        assertThat(updatedUser.getFirstName()).isEqualTo("New");
        assertThat(updatedUser.getLastName()).isEqualTo("Name");
    }

    @Test
    void updateUser_WhenUserDoesNotExist_ReturnsNotFound() throws Exception {
        UpdateUserRequest request = new UpdateUserRequest();
        request.setUid("nonexistent-uid");
        request.setEmail("updated@example.com");

        when(firebaseAuth.updateUser(any(UserRecord.UpdateRequest.class)))
                .thenThrow(new FirebaseAuthException(
                        ErrorCode.NOT_FOUND,
                        "User not found",
                        null,
                        null,
                        AuthErrorCode.USER_NOT_FOUND
                ));

        mockMvc.perform(put("/api/v1/admin/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("User not found"));
    }

    @Test
    void updateUser_PartialUpdate_OnlyUpdatesSpecifiedFields() throws Exception {
        User existingUser = User.builder()
                .uid("partial-uid")
                .firstName("Original")
                .lastName("Name")
                .build();
        userRepository.save(existingUser);

        UpdateUserRequest request = new UpdateUserRequest();
        request.setUid("partial-uid");
        request.setFirstName("Updated");

        UserRecord firebaseUser = mock(UserRecord.class);
        when(firebaseUser.getUid()).thenReturn("partial-uid");
        when(firebaseUser.getEmail()).thenReturn("original@example.com");
        when(firebaseUser.getCustomClaims()).thenReturn(
                Map.of("roles", List.of("ROLE_USER"))
        );
        when(firebaseAuth.updateUser(any(UserRecord.UpdateRequest.class)))
                .thenReturn(firebaseUser);

        mockMvc.perform(put("/api/v1/admin/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());

        User updatedUser = userRepository.findByUid("partial-uid").orElseThrow();
        assertThat(updatedUser.getFirstName()).isEqualTo("Updated");
        assertThat(updatedUser.getLastName()).isEqualTo("Name");
    }

    // DELETE

    @Test
    void deleteUser_WhenUserExists_DeletesFromBothFirebaseAndDatabase() throws Exception {
        User userToDelete = User.builder()
                .uid("delete-uid")
                .firstName("To")
                .lastName("Delete")
                .build();
        userRepository.save(userToDelete);

        doNothing().when(firebaseAuth).deleteUser("delete-uid");

        mockMvc.perform(delete("/api/v1/admin/users")
                        .param("uid", "delete-uid"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("User deleted successfully"));

        assertThat(userRepository.findByUid("delete-uid")).isEmpty();
    }

    @Test
    void deleteUser_WhenUserDoesNotExist_ReturnsNotFound() throws Exception {
        doThrow(new FirebaseAuthException(
                ErrorCode.NOT_FOUND,
                "User not found",
                null,
                null,
                AuthErrorCode.USER_NOT_FOUND
        )).when(firebaseAuth).deleteUser("nonexistent-uid");

        mockMvc.perform(delete("/api/v1/admin/users")
                        .param("uid", "nonexistent-uid"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("User not found"));
    }

    @Test
    void deleteUser_WithEmptyUid_ReturnsBadRequest() throws Exception {
        mockMvc.perform(delete("/api/v1/admin/users")
                        .param("uid", ""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("UID must be provided"));
    }

    @Test
    void deleteUser_WithoutUidParameter_ReturnsBadRequest() throws Exception {
        mockMvc.perform(delete("/api/v1/admin/users"))
                .andExpect(status().isBadRequest());
    }

    // BULK
    @Test
    void bulkImportUsers_WithValidCsv_CreatesAllUsers() throws Exception {
        String csvContent = "user1@example.com,password1,John,Doe,ROLE_USER\n" +
                "user2@example.com,password2,Jane,Smith,ROLE_INSTRUCTOR";

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "users.csv",
                "text/csv",
                csvContent.getBytes()
        );

        UserRecord user1 = mock(UserRecord.class);
        when(user1.getUid()).thenReturn("uid-1");
        when(user1.getEmail()).thenReturn("user1@example.com");
        when(user1.getCustomClaims()).thenReturn(Map.of("roles", List.of("ROLE_USER")));

        UserRecord user2 = mock(UserRecord.class);
        when(user2.getUid()).thenReturn("uid-2");
        when(user2.getEmail()).thenReturn("user2@example.com");
        when(user2.getCustomClaims()).thenReturn(Map.of("roles", List.of("ROLE_INSTRUCTOR")));

        when(firebaseAuth.createUser(any(UserRecord.CreateRequest.class)))
                .thenReturn(user1)
                .thenReturn(user2);

        mockMvc.perform(multipart("/api/v1/admin/users/bulk")
                        .file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.successCount").value(2))
                .andExpect(jsonPath("$.failures").isEmpty());

        assertThat(userRepository.count()).isEqualTo(2);
        assertThat(userRepository.findByUid("uid-1")).isPresent();
        assertThat(userRepository.findByUid("uid-2")).isPresent();
    }

    @Test
    void bulkImportUsers_WithInvalidLines_ReportsFailures() throws Exception {
        String csvContent = "user1@example.com,password1,John,Doe,ROLE_USER\n" +
                "invalid,line\n" +
                "user2@example.com,password2,Jane,Smith,ROLE_USER";

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "users.csv",
                "text/csv",
                csvContent.getBytes()
        );

        UserRecord user1 = mock(UserRecord.class);
        when(user1.getUid()).thenReturn("uid-1");
        when(user1.getEmail()).thenReturn("user1@example.com");
        when(user1.getCustomClaims()).thenReturn(Map.of("roles", List.of("ROLE_USER")));

        UserRecord user2 = mock(UserRecord.class);
        when(user2.getUid()).thenReturn("uid-2");
        when(user2.getEmail()).thenReturn("user2@example.com");
        when(user2.getCustomClaims()).thenReturn(Map.of("roles", List.of("ROLE_INSTRUCTOR")));

        when(firebaseAuth.createUser(any(UserRecord.CreateRequest.class)))
                .thenReturn(user1)
                .thenReturn(user2);

        mockMvc.perform(multipart("/api/v1/admin/users/bulk")
                        .file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.successCount").value(2))
                .andExpect(jsonPath("$.failures", hasSize(1)))
                .andExpect(jsonPath("$.failures[0]").value(containsString("Line 2")));

        assertThat(userRepository.count()).isEqualTo(2);
    }

    @Test
    void bulkImportUsers_WithEmptyFile_ReturnsBadRequest() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "users.csv",
                "text/csv",
                new byte[0]
        );

        mockMvc.perform(multipart("/api/v1/admin/users/bulk")
                        .file(file))
                .andExpect(status().isBadRequest());

        assertThat(userRepository.count()).isZero();
    }
}
