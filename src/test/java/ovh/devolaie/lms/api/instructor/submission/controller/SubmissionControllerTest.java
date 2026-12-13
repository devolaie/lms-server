package ovh.devolaie.lms.api.instructor.submission.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.firebase.auth.FirebaseAuth;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ovh.devolaie.lms.api.instructor.submission.service.SubmissionService;
import ovh.devolaie.lms.database.dto.request.GradeSubmissionRequest;
import ovh.devolaie.lms.database.dto.response.SubmissionDetailResponse;
import ovh.devolaie.lms.database.dto.response.SubmissionResponse;
import ovh.devolaie.lms.database.dto.response.SubmissionStatsResponse;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static ovh.devolaie.lms.util.user.TestSecurityUtils.mockInstructor;

@WebMvcTest(SubmissionController.class)
@ActiveProfiles({"test", "submissionTest"})
public class SubmissionControllerTest {
    @MockitoBean
    private FirebaseAuth firebaseAuth;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private SubmissionService submissionService;

    private static final String INSTRUCTOR_UID = "instructor-123";
    private static final Long COURSE_ID = 1L;
    private static final Long ASSIGNMENT_ID = 10L;
    private static final Long SUBMISSION_ID = 100L;

    @Test
    void getAllSubmissions_ReturnsListOfSubmissions() throws Exception {
        List<SubmissionResponse> submissions = List.of(
                SubmissionResponse.builder()
                        .submissionId(1L)
                        .assignmentId(ASSIGNMENT_ID)
                        .userUid("student-1")
                        .firstName("John")
                        .lastName("Doe")
                        .marks(85)
                        .submittedAt(LocalDateTime.now())
                        .graded(true)
                        .build(),
                SubmissionResponse.builder()
                        .submissionId(2L)
                        .assignmentId(ASSIGNMENT_ID)
                        .userUid("student-2")
                        .firstName("Jane")
                        .lastName("Smith")
                        .marks(null)
                        .submittedAt(LocalDateTime.now())
                        .graded(false)
                        .build()
        );

        when(submissionService.getSubmissionsForAssignment(ASSIGNMENT_ID, INSTRUCTOR_UID))
                .thenReturn(submissions);

        mockMvc.perform(get("/api/v1/instructor/courses/{courseId}/assignments/{assignmentId}/submissions",
                        COURSE_ID, ASSIGNMENT_ID)
                        .with(mockInstructor(INSTRUCTOR_UID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].graded").value(true))
                .andExpect(jsonPath("$[1].graded").value(false))
                .andExpect(jsonPath("$[0].firstName").value("John"))
                .andExpect(jsonPath("$[1].firstName").value("Jane"));

        verify(submissionService).getSubmissionsForAssignment(ASSIGNMENT_ID, INSTRUCTOR_UID);
    }

    @Test
    void getAllSubmissions_WhenNoSubmissions_ReturnsEmptyList() throws Exception {
        when(submissionService.getSubmissionsForAssignment(ASSIGNMENT_ID, INSTRUCTOR_UID))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/v1/instructor/courses/{courseId}/assignments/{assignmentId}/submissions",
                        COURSE_ID, ASSIGNMENT_ID)
                        .with(mockInstructor(INSTRUCTOR_UID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void getSubmission_WhenExists_ReturnsDetailedSubmission() throws Exception {
        SubmissionDetailResponse response = SubmissionDetailResponse.builder()
                .submissionId(SUBMISSION_ID)
                .assignmentId(ASSIGNMENT_ID)
                .assignmentName("Test Assignment")
                .userUid("student-1")
                .firstName("John")
                .lastName("Doe")
                .submittedData("student code here")
                .marks(85)
                .submittedAt(LocalDateTime.now())
                .validationResponse("Good work")
                .graded(true)
                .build();

        when(submissionService.getSubmission(SUBMISSION_ID, INSTRUCTOR_UID))
                .thenReturn(Optional.of(response));

        mockMvc.perform(get("/api/v1/instructor/courses/{courseId}/assignments/{assignmentId}/submissions/{submissionId}",
                        COURSE_ID, ASSIGNMENT_ID, SUBMISSION_ID)
                        .with(mockInstructor(INSTRUCTOR_UID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.submissionId").value(SUBMISSION_ID))
                .andExpect(jsonPath("$.firstName").value("John"))
                .andExpect(jsonPath("$.submittedData").value("student code here"))
                .andExpect(jsonPath("$.marks").value(85))
                .andExpect(jsonPath("$.graded").value(true));
    }

    @Test
    void getSubmission_WhenNotFound_ReturnsNotFound() throws Exception {
        when(submissionService.getSubmission(SUBMISSION_ID, INSTRUCTOR_UID))
                .thenReturn(Optional.empty());

        mockMvc.perform(get("/api/v1/instructor/courses/{courseId}/assignments/{assignmentId}/submissions/{submissionId}",
                        COURSE_ID, ASSIGNMENT_ID, SUBMISSION_ID)
                        .with(mockInstructor(INSTRUCTOR_UID)))
                .andExpect(status().isNotFound());
    }

    @Test
    void gradeSubmission_WithValidRequest_ReturnsGradedSubmission() throws Exception {
        GradeSubmissionRequest request = GradeSubmissionRequest.builder()
                .marks(90)
                .validationResponse("Excellent work!")
                .build();

        SubmissionResponse response = SubmissionResponse.builder()
                .submissionId(SUBMISSION_ID)
                .assignmentId(ASSIGNMENT_ID)
                .userUid("student-1")
                .firstName("John")
                .lastName("Doe")
                .marks(90)
                .submittedAt(LocalDateTime.now())
                .graded(true)
                .build();

        when(submissionService.gradeSubmission(eq(SUBMISSION_ID), eq(INSTRUCTOR_UID), any()))
                .thenReturn(Optional.of(response));

        mockMvc.perform(put("/api/v1/instructor/courses/{courseId}/assignments/{assignmentId}/submissions/{submissionId}/grade",
                        COURSE_ID, ASSIGNMENT_ID, SUBMISSION_ID)
                        .with(mockInstructor(INSTRUCTOR_UID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.marks").value(90))
                .andExpect(jsonPath("$.graded").value(true));

        verify(submissionService).gradeSubmission(eq(SUBMISSION_ID), eq(INSTRUCTOR_UID), any());
    }

    @Test
    void gradeSubmission_WithNegativeMarks_ReturnsBadRequest() throws Exception {
        GradeSubmissionRequest request = GradeSubmissionRequest.builder()
                .marks(-10)
                .build();

        mockMvc.perform(put("/api/v1/instructor/courses/{courseId}/assignments/{assignmentId}/submissions/{submissionId}/grade",
                        COURSE_ID, ASSIGNMENT_ID, SUBMISSION_ID)
                        .with(mockInstructor(INSTRUCTOR_UID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(submissionService, never()).gradeSubmission(anyLong(), anyString(), any());
    }

    @Test
    void gradeSubmission_WithMarksOver100_ReturnsBadRequest() throws Exception {
        GradeSubmissionRequest request = GradeSubmissionRequest.builder()
                .marks(150)
                .build();

        mockMvc.perform(put("/api/v1/instructor/courses/{courseId}/assignments/{assignmentId}/submissions/{submissionId}/grade",
                        COURSE_ID, ASSIGNMENT_ID, SUBMISSION_ID)
                        .with(mockInstructor(INSTRUCTOR_UID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(submissionService, never()).gradeSubmission(anyLong(), anyString(), any());
    }

    @Test
    void gradeSubmission_WithNullMarks_ReturnsBadRequest() throws Exception {
        GradeSubmissionRequest request = GradeSubmissionRequest.builder()
                .marks(null)
                .build();

        mockMvc.perform(put("/api/v1/instructor/courses/{courseId}/assignments/{assignmentId}/submissions/{submissionId}/grade",
                        COURSE_ID, ASSIGNMENT_ID, SUBMISSION_ID)
                        .with(mockInstructor(INSTRUCTOR_UID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(submissionService, never()).gradeSubmission(anyLong(), anyString(), any());
    }

    @Test
    void gradeSubmission_WhenNotFound_ReturnsNotFound() throws Exception {
        GradeSubmissionRequest request = GradeSubmissionRequest.builder()
                .marks(90)
                .build();

        when(submissionService.gradeSubmission(eq(SUBMISSION_ID), eq(INSTRUCTOR_UID), any()))
                .thenReturn(Optional.empty());

        mockMvc.perform(put("/api/v1/instructor/courses/{courseId}/assignments/{assignmentId}/submissions/{submissionId}/grade",
                        COURSE_ID, ASSIGNMENT_ID, SUBMISSION_ID)
                        .with(mockInstructor(INSTRUCTOR_UID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void gradeSubmission_WithoutValidationResponse_Success() throws Exception {
        GradeSubmissionRequest request = GradeSubmissionRequest.builder()
                .marks(75)
                .validationResponse(null)
                .build();

        SubmissionResponse response = SubmissionResponse.builder()
                .submissionId(SUBMISSION_ID)
                .marks(75)
                .graded(true)
                .build();

        when(submissionService.gradeSubmission(eq(SUBMISSION_ID), eq(INSTRUCTOR_UID), any()))
                .thenReturn(Optional.of(response));

        mockMvc.perform(put("/api/v1/instructor/courses/{courseId}/assignments/{assignmentId}/submissions/{submissionId}/grade",
                        COURSE_ID, ASSIGNMENT_ID, SUBMISSION_ID)
                        .with(mockInstructor(INSTRUCTOR_UID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
    }

    @Test
    void getSubmissionStats_ReturnsStatistics() throws Exception {
        SubmissionStatsResponse stats = SubmissionStatsResponse.builder()
                .assignmentId(ASSIGNMENT_ID)
                .totalSubmissions(10)
                .gradedSubmissions(7)
                .ungradedSubmissions(3)
                .averageMarks(82.5)
                .build();

        when(submissionService.getSubmissionStats(ASSIGNMENT_ID, INSTRUCTOR_UID))
                .thenReturn(Optional.of(stats));

        mockMvc.perform(get("/api/v1/instructor/courses/{courseId}/assignments/{assignmentId}/submissions/stats",
                        COURSE_ID, ASSIGNMENT_ID)
                        .with(mockInstructor(INSTRUCTOR_UID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalSubmissions").value(10))
                .andExpect(jsonPath("$.gradedSubmissions").value(7))
                .andExpect(jsonPath("$.ungradedSubmissions").value(3))
                .andExpect(jsonPath("$.averageMarks").value(82.5));
    }

    @Test
    void getSubmissionStats_WhenAssignmentNotOwned_ReturnsNotFound() throws Exception {
        when(submissionService.getSubmissionStats(ASSIGNMENT_ID, INSTRUCTOR_UID))
                .thenReturn(Optional.empty());

        mockMvc.perform(get("/api/v1/instructor/courses/{courseId}/assignments/{assignmentId}/submissions/stats",
                        COURSE_ID, ASSIGNMENT_ID)
                        .with(mockInstructor(INSTRUCTOR_UID)))
                .andExpect(status().isNotFound());
    }
}
