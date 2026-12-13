package ovh.devolaie.lms.api.admin.users.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.firebase.ErrorCode;
import com.google.firebase.auth.AuthErrorCode;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ovh.devolaie.lms.api.admin.users.service.UserService;
import ovh.devolaie.lms.database.dto.request.CreateUserRequest;
import ovh.devolaie.lms.database.dto.request.UpdateUserRequest;
import ovh.devolaie.lms.database.dto.response.BulkUserResult;
import ovh.devolaie.lms.database.dto.response.UserResponse;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
@ActiveProfiles({"test", "userTest"})
public class UserControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private FirebaseAuth firebaseAuth;

    @Test
    void createUser_WithValidRequest_ReturnsCreated() throws Exception {
        CreateUserRequest request = CreateUserRequest.builder()
                .email("test@example.com")
                .password("password123")
                .firstName("John")
                .lastName("Smith")
                .roles(List.of("ROLE_USER"))
                .build();

        UserResponse response = UserResponse.builder()
                .uid("test-uid-123")
                .email("test@example.com")
                .firstName("John")
                .lastName("Smith")
                .roles(List.of("ROLE_USER"))
                .build();

        when(userService.createUser(any(CreateUserRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/v1/admin/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.uid").value("test-uid-123"))
                .andExpect(jsonPath("$.email").value("test@example.com"))
                .andExpect(jsonPath("$.firstName").value("John"))
                .andExpect(jsonPath("$.lastName").value("Smith"))
                .andExpect(jsonPath("$.roles[0]").value("ROLE_USER"));

        verify(userService).createUser(any(CreateUserRequest.class));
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

        verify(userService, never()).createUser(any(CreateUserRequest.class));
    }

    @Test
    void createUser_WithMissingRequiredFields_ReturnsBadRequest() throws Exception {
        CreateUserRequest request = CreateUserRequest.builder()
                .email("test@example.com")
                .build();

        mockMvc.perform(post("/api/v1/admin/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(userService, never()).createUser(any(CreateUserRequest.class));
    }

    @Test
    void createUser_WithShortPassword_ReturnsBadRequest() throws Exception {
        CreateUserRequest request = CreateUserRequest.builder()
                .email("test@example.com")
                .password("12345")
                .firstName("John")
                .lastName("Smith")
                .build();

        mockMvc.perform(post("/api/v1/admin/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(userService, never()).createUser(any(CreateUserRequest.class));
    }

    @Test
    void createUser_WithInvalidRole_ReturnsBadRequest() throws Exception {
        CreateUserRequest request = CreateUserRequest.builder()
                .email("test@example.com")
                .password("password123")
                .firstName("John")
                .lastName("Smith")
                .roles(List.of("INVALID_ROLE"))
                .build();

        when(userService.createUser(any(CreateUserRequest.class)))
                .thenThrow(new IllegalArgumentException("Invalid role: INVALID_ROLE"));

        mockMvc.perform(post("/api/v1/admin/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Invalid role: INVALID_ROLE"));
    }

    @Test
    void getUserByEmail_WhenUserExists_ReturnsUser() throws Exception {
        UserResponse response = UserResponse.builder()
                .uid("test-uid-123")
                .email("test@example.com")
                .firstName("John")
                .lastName("Smith")
                .roles(List.of("ROLE_USER"))
                .build();

        when(userService.getUserByEmail("test@example.com")).thenReturn(response);

        mockMvc.perform(get("/api/v1/admin/users")
                        .param("email", "test@example.com"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.uid").value("test-uid-123"))
                .andExpect(jsonPath("$.email").value("test@example.com"))
                .andExpect(jsonPath("$.firstName").value("John"))
                .andExpect(jsonPath("$.lastName").value("Smith"));

        verify(userService).getUserByEmail("test@example.com");
    }

    @Test
    void getUserByEmail_WhenUserNotFound_ReturnsNotFound() throws Exception {
        when(userService.getUserByEmail("notfound@example.com"))
                .thenThrow(new FirebaseAuthException(
                        ErrorCode.NOT_FOUND,
                        "User not found",
                        null,
                        null,
                        AuthErrorCode.USER_NOT_FOUND
                ));

        mockMvc.perform(get("/api/v1/admin/users")
                        .param("email", "notfound@example.com"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("User with email notfound@example.com not found"));
    }

    @Test
    void getUserByEmail_WhenDataInconsistency_ReturnsInternalServerError() throws Exception {
        when(userService.getUserByEmail("test@example.com"))
                .thenThrow(new IllegalStateException("User exists in Firebase but not in local database"));

        mockMvc.perform(get("/api/v1/admin/users")
                        .param("email", "test@example.com"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void updateUser_WithValidRequest_ReturnsUpdatedUser() throws Exception {
        UpdateUserRequest request = new UpdateUserRequest();
        request.setUid("test-uid-123");
        request.setEmail("newemail@example.com");
        request.setFirstName("Jane");
        request.setLastName("Smith");
        request.setRoles(List.of("ROLE_ADMIN"));

        UserResponse response = UserResponse.builder()
                .uid("test-uid-123")
                .email("newemail@example.com")
                .firstName("Jane")
                .lastName("Smith")
                .roles(List.of("ROLE_ADMIN"))
                .build();

        when(userService.updateUser(any(UpdateUserRequest.class))).thenReturn(response);

        mockMvc.perform(put("/api/v1/admin/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.uid").value("test-uid-123"))
                .andExpect(jsonPath("$.email").value("newemail@example.com"))
                .andExpect(jsonPath("$.firstName").value("Jane"))
                .andExpect(jsonPath("$.lastName").value("Smith"));

        verify(userService).updateUser(any(UpdateUserRequest.class));
    }

    @Test
    void updateUser_WithMissingUid_ReturnsBadRequest() throws Exception {
        UpdateUserRequest request = new UpdateUserRequest();
        request.setEmail("newemail@example.com");

        mockMvc.perform(put("/api/v1/admin/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(userService, never()).updateUser(any(UpdateUserRequest.class));
    }

    @Test
    void updateUser_WhenUserNotFound_ReturnsNotFound() throws Exception {
        UpdateUserRequest request = new UpdateUserRequest();
        request.setUid("nonexistent-uid");
        request.setEmail("newemail@example.com");

        when(userService.updateUser(any(UpdateUserRequest.class)))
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
    void deleteUser_WithValidUid_ReturnsSuccess() throws Exception {
        doNothing().when(userService).deleteUser("test-uid-123");

        mockMvc.perform(delete("/api/v1/admin/users")
                        .param("uid", "test-uid-123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("User deleted successfully"));

        verify(userService).deleteUser("test-uid-123");
    }

    @Test
    void deleteUser_WithEmptyUid_ReturnsBadRequest() throws Exception {
        mockMvc.perform(delete("/api/v1/admin/users")
                        .param("uid", ""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("UID must be provided"));

        verify(userService, never()).deleteUser(anyString());
    }

    @Test
    void deleteUser_WithNullUid_ReturnsBadRequest() throws Exception {
        mockMvc.perform(delete("/api/v1/admin/users"))
                .andExpect(status().isBadRequest());

        verify(userService, never()).deleteUser(anyString());
    }

    @Test
    void deleteUser_WhenUserNotFound_ReturnsNotFound() throws Exception {
        doThrow(new FirebaseAuthException(
                ErrorCode.NOT_FOUND,
                "User not found",
                null,
                null,
                AuthErrorCode.USER_NOT_FOUND
        )).when(userService).deleteUser("nonexistent-uid");

        mockMvc.perform(delete("/api/v1/admin/users")
                        .param("uid", "nonexistent-uid"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("User not found"));
    }

    @Test
    void bulkImportUsers_WithValidFile_ReturnsResult() throws Exception {
        String csvContent = "user1@example.com,password1,John,Smith,ROLE_USER\n" +
                "user2@example.com,password2,Jane,Smith,ROLE_INSTRUCTOR";

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "users.csv",
                "text/csv",
                csvContent.getBytes()
        );

        BulkUserResult result = new BulkUserResult(2, List.of());
        when(userService.importUsersFromCsv(any())).thenReturn(result);

        mockMvc.perform(multipart("/api/v1/admin/users/bulk")
                        .file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.successCount").value(2))
                .andExpect(jsonPath("$.failures").isEmpty());

        verify(userService).importUsersFromCsv(any());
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

        verify(userService, never()).importUsersFromCsv(any());
    }

    @Test
    void bulkImportUsers_WithPartialFailures_ReturnsResultWithFailures() throws Exception {
        String csvContent = "user1@example.com,password1,John,Smith,ROLE_USER\n" +
                "invalid-line\n" +
                "user2@example.com,password2,Jane,Smith,ROLE_USER";

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "users.csv",
                "text/csv",
                csvContent.getBytes()
        );

        BulkUserResult result = new BulkUserResult(2, List.of("Line 2: Invalid format"));
        when(userService.importUsersFromCsv(any())).thenReturn(result);

        mockMvc.perform(multipart("/api/v1/admin/users/bulk")
                        .file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.successCount").value(2))
                .andExpect(jsonPath("$.failures").isArray())
                .andExpect(jsonPath("$.failures[0]").value("Line 2: Invalid format"));
    }
}
