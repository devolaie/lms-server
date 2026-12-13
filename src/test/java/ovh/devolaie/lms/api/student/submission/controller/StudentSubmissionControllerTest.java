package ovh.devolaie.lms.api.student.submission.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.firebase.auth.FirebaseAuth;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ovh.devolaie.lms.api.student.submission.service.StudentSubmissionService;
import ovh.devolaie.lms.database.dto.request.CreateSubmissionRequest;
import ovh.devolaie.lms.database.dto.request.UpdateSubmissionRequest;
import ovh.devolaie.lms.database.dto.response.DeleteSubmissionResponse;
import ovh.devolaie.lms.database.dto.response.StudentSubmissionResponse;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static ovh.devolaie.lms.util.user.TestSecurityUtils.mockUser;

@ActiveProfiles({"test", "studentSubmissionTest"})
@WebMvcTest(StudentSubmissionController.class)
public class StudentSubmissionControllerTest {
    @MockitoBean
    private FirebaseAuth firebaseAuth;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private StudentSubmissionService studentSubmissionService;

    private static final String STUDENT_UID = "student-uid-123";

    @Test
    void submitAssignment_WithValidData_ReturnsCreated() throws Exception {
        CreateSubmissionRequest request = CreateSubmissionRequest.builder()
                .assignmentId(10L)
                .submittedData("My solution")
                .build();

        StudentSubmissionResponse response = StudentSubmissionResponse.builder()
                .submissionId(100L)
                .assignmentId(10L)
                .assignmentName("Test Assignment")
                .submittedData("My solution")
                .validationResponse("All tests passed")
                .marks(null)
                .submittedAt(LocalDateTime.now())
                .validated(true)
                .graded(false)
                .build();

        when(studentSubmissionService.submitAssignment(eq(STUDENT_UID), any(CreateSubmissionRequest.class)))
                .thenReturn(Optional.of(response));

        mockMvc.perform(post("/api/v1/student/submissions")
                        .with(mockUser(STUDENT_UID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.submissionId").value(100))
                .andExpect(jsonPath("$.assignmentName").value("Test Assignment"))
                .andExpect(jsonPath("$.validationResponse").value("All tests passed"))
                .andExpect(jsonPath("$.validated").value(true))
                .andExpect(jsonPath("$.graded").value(false));

        verify(studentSubmissionService).submitAssignment(eq(STUDENT_UID), any(CreateSubmissionRequest.class));
    }

    @Test
    void submitAssignment_WhenNotEnrolled_ReturnsBadRequest() throws Exception {
        CreateSubmissionRequest request = CreateSubmissionRequest.builder()
                .assignmentId(10L)
                .submittedData("My solution")
                .build();

        when(studentSubmissionService.submitAssignment(eq(STUDENT_UID), any(CreateSubmissionRequest.class)))
                .thenReturn(Optional.empty());

        mockMvc.perform(post("/api/v1/student/submissions")
                        .with(mockUser(STUDENT_UID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void submitAssignment_WithMissingAssignmentId_ReturnsBadRequest() throws Exception {
        CreateSubmissionRequest request = CreateSubmissionRequest.builder()
                .submittedData("My solution")
                .build();

        mockMvc.perform(post("/api/v1/student/submissions")
                        .with(mockUser(STUDENT_UID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(studentSubmissionService, never()).submitAssignment(any(), any());
    }

    @Test
    void submitAssignment_WithMissingSubmittedData_ReturnsBadRequest() throws Exception {
        CreateSubmissionRequest request = CreateSubmissionRequest.builder()
                .assignmentId(10L)
                .build();

        mockMvc.perform(post("/api/v1/student/submissions")
                        .with(mockUser(STUDENT_UID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(studentSubmissionService, never()).submitAssignment(any(), any());
    }

    @Test
    void submitAssignment_WithValidationFailure_StillCreates() throws Exception {
        CreateSubmissionRequest request = CreateSubmissionRequest.builder()
                .assignmentId(10L)
                .submittedData("Bad solution")
                .build();

        StudentSubmissionResponse response = StudentSubmissionResponse.builder()
                .submissionId(100L)
                .assignmentId(10L)
                .assignmentName("Test Assignment")
                .submittedData("Bad solution")
                .validationResponse("Tests failed: 2/10 passed")
                .validated(true)
                .graded(false)
                .build();

        when(studentSubmissionService.submitAssignment(eq(STUDENT_UID), any(CreateSubmissionRequest.class)))
                .thenReturn(Optional.of(response));

        mockMvc.perform(post("/api/v1/student/submissions")
                        .with(mockUser(STUDENT_UID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.validationResponse").value("Tests failed: 2/10 passed"));
    }

    @Test
    void updateSubmission_WithValidData_ReturnsOk() throws Exception {
        UpdateSubmissionRequest request = UpdateSubmissionRequest.builder()
                .submittedData("Updated solution")
                .build();

        StudentSubmissionResponse response = StudentSubmissionResponse.builder()
                .submissionId(100L)
                .assignmentId(10L)
                .assignmentName("Test Assignment")
                .submittedData("Updated solution")
                .validationResponse("All tests passed")
                .marks(null)
                .validated(true)
                .graded(false)
                .build();

        when(studentSubmissionService.updateSubmission(eq(100L), eq(STUDENT_UID), any(UpdateSubmissionRequest.class)))
                .thenReturn(Optional.of(response));

        mockMvc.perform(put("/api/v1/student/submissions/100")
                        .with(mockUser(STUDENT_UID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.submissionId").value(100))
                .andExpect(jsonPath("$.submittedData").value("Updated solution"))
                .andExpect(jsonPath("$.marks").doesNotExist())
                .andExpect(jsonPath("$.graded").value(false));

        verify(studentSubmissionService).updateSubmission(eq(100L), eq(STUDENT_UID), any(UpdateSubmissionRequest.class));
    }

    @Test
    void updateSubmission_WhenNotOwner_ReturnsNotFound() throws Exception {
        UpdateSubmissionRequest request = UpdateSubmissionRequest.builder()
                .submittedData("Updated solution")
                .build();

        when(studentSubmissionService.updateSubmission(eq(100L), eq(STUDENT_UID), any(UpdateSubmissionRequest.class)))
                .thenReturn(Optional.empty());

        mockMvc.perform(put("/api/v1/student/submissions/100")
                        .with(mockUser(STUDENT_UID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Submission not found or you don't have access"));
    }

    @Test
    void updateSubmission_WithMissingSubmittedData_ReturnsBadRequest() throws Exception {
        UpdateSubmissionRequest request = UpdateSubmissionRequest.builder().build();

        mockMvc.perform(put("/api/v1/student/submissions/100")
                        .with(mockUser(STUDENT_UID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(studentSubmissionService, never()).updateSubmission(any(), any(), any());
    }

    @Test
    void updateSubmission_ClearsInstructorGrade() throws Exception {
        UpdateSubmissionRequest request = UpdateSubmissionRequest.builder()
                .submittedData("Updated solution")
                .build();

        StudentSubmissionResponse response = StudentSubmissionResponse.builder()
                .submissionId(100L)
                .assignmentId(10L)
                .assignmentName("Test Assignment")
                .submittedData("Updated solution")
                .marks(null)
                .graded(false)
                .build();

        when(studentSubmissionService.updateSubmission(eq(100L), eq(STUDENT_UID), any(UpdateSubmissionRequest.class)))
                .thenReturn(Optional.of(response));

        mockMvc.perform(put("/api/v1/student/submissions/100")
                        .with(mockUser(STUDENT_UID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.marks").doesNotExist())
                .andExpect(jsonPath("$.graded").value(false));
    }

    @Test
    void deleteSubmission_WhenOwner_ReturnsOk() throws Exception {
        DeleteSubmissionResponse response = DeleteSubmissionResponse.builder()
                .message("Submission deleted successfully")
                .assignmentId(10L)
                .build();

        when(studentSubmissionService.deleteSubmission(100L, STUDENT_UID))
                .thenReturn(Optional.of(response));

        mockMvc.perform(delete("/api/v1/student/submissions/100")
                        .with(mockUser(STUDENT_UID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Submission deleted successfully"))
                .andExpect(jsonPath("$.assignmentId").value(10));

        verify(studentSubmissionService).deleteSubmission(100L, STUDENT_UID);
    }

    @Test
    void deleteSubmission_WhenNotOwner_ReturnsNotFound() throws Exception {
        when(studentSubmissionService.deleteSubmission(100L, STUDENT_UID))
                .thenReturn(Optional.empty());

        mockMvc.perform(delete("/api/v1/student/submissions/100")
                        .with(mockUser(STUDENT_UID)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Submission not found or you don't have access"));
    }

    @Test
    void deleteSubmission_WhenNotFound_ReturnsNotFound() throws Exception {
        when(studentSubmissionService.deleteSubmission(999L, STUDENT_UID))
                .thenReturn(Optional.empty());

        mockMvc.perform(delete("/api/v1/student/submissions/999")
                        .with(mockUser(STUDENT_UID)))
                .andExpect(status().isNotFound());
    }

    @Test
    void getMySubmission_WhenExists_ReturnsSubmission() throws Exception {
        StudentSubmissionResponse response = StudentSubmissionResponse.builder()
                .submissionId(100L)
                .assignmentId(10L)
                .assignmentName("Test Assignment")
                .submittedData("My solution")
                .validationResponse("All tests passed")
                .marks(95)
                .submittedAt(LocalDateTime.now())
                .validated(true)
                .graded(true)
                .build();

        when(studentSubmissionService.getMySubmission(10L, STUDENT_UID))
                .thenReturn(Optional.of(response));

        mockMvc.perform(get("/api/v1/student/submissions/assignment/10")
                        .with(mockUser(STUDENT_UID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.submissionId").value(100))
                .andExpect(jsonPath("$.assignmentId").value(10))
                .andExpect(jsonPath("$.marks").value(95))
                .andExpect(jsonPath("$.graded").value(true));

        verify(studentSubmissionService).getMySubmission(10L, STUDENT_UID);
    }
}
