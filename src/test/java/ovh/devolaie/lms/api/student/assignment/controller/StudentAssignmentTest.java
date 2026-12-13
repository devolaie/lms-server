package ovh.devolaie.lms.api.student.assignment.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.firebase.auth.FirebaseAuth;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ovh.devolaie.lms.api.student.assignment.service.StudentAssignmentService;
import ovh.devolaie.lms.database.dto.response.StudentAssignmentDetailResponse;
import ovh.devolaie.lms.database.dto.response.StudentAssignmentResponse;
import ovh.devolaie.lms.database.dto.response.StudentSubmissionStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static ovh.devolaie.lms.util.user.TestSecurityUtils.mockUser;

@ActiveProfiles({"test", "studentAssignmentTest"})
@WebMvcTest(StudentAssignmentController.class)
public class StudentAssignmentTest {
    @MockitoBean
    private FirebaseAuth firebaseAuth;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private StudentAssignmentService studentAssignmentService;

    private static final String STUDENT_UID = "student-uid-123";
    private static final Long COURSE_ID = 1L;
    private static final Long ASSIGNMENT_ID = 10L;

    @Test
    void getCourseAssignments_ReturnsAssignments() throws Exception {
        StudentAssignmentResponse assignment1 = StudentAssignmentResponse.builder()
                .assignmentId(1L)
                .courseId(COURSE_ID)
                .name("Assignment 1")
                .description("Description 1")
                .sim("test-service")
                .orderNum(1)
                .hasSubmission(true)
                .marks(85)
                .build();

        StudentAssignmentResponse assignment2 = StudentAssignmentResponse.builder()
                .assignmentId(2L)
                .courseId(COURSE_ID)
                .name("Assignment 2")
                .description("Description 2")
                .orderNum(2)
                .hasSubmission(false)
                .marks(null)
                .build();

        when(studentAssignmentService.getCourseAssignments(COURSE_ID, STUDENT_UID))
                .thenReturn(List.of(assignment1, assignment2));

        mockMvc.perform(get("/api/v1/student/courses/{courseId}/assignments", COURSE_ID)
                        .with(mockUser(STUDENT_UID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].assignmentId").value(1))
                .andExpect(jsonPath("$[0].name").value("Assignment 1"))
                .andExpect(jsonPath("$[0].hasSubmission").value(true))
                .andExpect(jsonPath("$[0].marks").value(85))
                .andExpect(jsonPath("$[1].assignmentId").value(2))
                .andExpect(jsonPath("$[1].hasSubmission").value(false))
                .andExpect(jsonPath("$[1].marks").doesNotExist());

        verify(studentAssignmentService).getCourseAssignments(COURSE_ID, STUDENT_UID);
    }

    @Test
    void getCourseAssignments_WhenNotEnrolled_ReturnsEmptyList() throws Exception {
        when(studentAssignmentService.getCourseAssignments(COURSE_ID, STUDENT_UID))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/v1/student/courses/{courseId}/assignments", COURSE_ID)
                        .with(mockUser(STUDENT_UID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void getCourseAssignments_WithMultipleAssignments_ReturnsAll() throws Exception {
        List<StudentAssignmentResponse> assignments = List.of(
                StudentAssignmentResponse.builder().assignmentId(1L).name("A1").build(),
                StudentAssignmentResponse.builder().assignmentId(2L).name("A2").build(),
                StudentAssignmentResponse.builder().assignmentId(3L).name("A3").build()
        );

        when(studentAssignmentService.getCourseAssignments(COURSE_ID, STUDENT_UID))
                .thenReturn(assignments);

        mockMvc.perform(get("/api/v1/student/courses/{courseId}/assignments", COURSE_ID)
                        .with(mockUser(STUDENT_UID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));
    }

    @Test
    void getAssignmentDetails_WhenExists_ReturnsDetails() throws Exception {
        StudentSubmissionStatus status = StudentSubmissionStatus.builder()
                .submitted(true)
                .submissionId(100L)
                .submittedData("Student's work")
                .marks(90)
                .validationResponse("All tests passed")
                .submittedAt(LocalDateTime.now())
                .graded(true)
                .build();

        StudentAssignmentDetailResponse details = StudentAssignmentDetailResponse.builder()
                .assignmentId(ASSIGNMENT_ID)
                .courseId(COURSE_ID)
                .courseName("Test Course")
                .name("Test Assignment")
                .description("Assignment Description")
                .sim("test-service")
                .orderNum(1)
                .submissionStatus(status)
                .build();

        when(studentAssignmentService.getAssignmentDetails(ASSIGNMENT_ID, STUDENT_UID))
                .thenReturn(Optional.of(details));

        mockMvc.perform(get("/api/v1/student/courses/{courseId}/assignments/{assignmentId}", COURSE_ID, ASSIGNMENT_ID)
                        .with(mockUser(STUDENT_UID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assignmentId").value(ASSIGNMENT_ID))
                .andExpect(jsonPath("$.courseName").value("Test Course"))
                .andExpect(jsonPath("$.name").value("Test Assignment"))
                .andExpect(jsonPath("$.submissionStatus.submitted").value(true))
                .andExpect(jsonPath("$.submissionStatus.marks").value(90))
                .andExpect(jsonPath("$.submissionStatus.graded").value(true));

        verify(studentAssignmentService).getAssignmentDetails(ASSIGNMENT_ID, STUDENT_UID);
    }

    @Test
    void getAssignmentDetails_WithoutSubmission_ShowsNotSubmitted() throws Exception {
        StudentSubmissionStatus status = StudentSubmissionStatus.builder()
                .submitted(false)
                .graded(false)
                .build();

        StudentAssignmentDetailResponse details = StudentAssignmentDetailResponse.builder()
                .assignmentId(ASSIGNMENT_ID)
                .courseId(COURSE_ID)
                .courseName("Test Course")
                .name("Test Assignment")
                .submissionStatus(status)
                .build();

        when(studentAssignmentService.getAssignmentDetails(ASSIGNMENT_ID, STUDENT_UID))
                .thenReturn(Optional.of(details));

        mockMvc.perform(get("/api/v1/student/courses/{courseId}/assignments/{assignmentId}", COURSE_ID, ASSIGNMENT_ID)
                        .with(mockUser(STUDENT_UID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.submissionStatus.submitted").value(false))
                .andExpect(jsonPath("$.submissionStatus.graded").value(false));
    }

    @Test
    void getAssignmentDetails_WhenNotFound_ReturnsNotFound() throws Exception {
        when(studentAssignmentService.getAssignmentDetails(ASSIGNMENT_ID, STUDENT_UID))
                .thenReturn(Optional.empty());

        mockMvc.perform(get("/api/v1/student/courses/{courseId}/assignments/{assignmentId}", COURSE_ID, ASSIGNMENT_ID)
                        .with(mockUser(STUDENT_UID)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Assignment not found or you don't have access"));
    }

    @Test
    void getAssignmentDetails_WhenNotEnrolled_ReturnsNotFound() throws Exception {
        when(studentAssignmentService.getAssignmentDetails(ASSIGNMENT_ID, STUDENT_UID))
                .thenReturn(Optional.empty());

        mockMvc.perform(get("/api/v1/student/courses/{courseId}/assignments/{assignmentId}", COURSE_ID, ASSIGNMENT_ID)
                        .with(mockUser(STUDENT_UID)))
                .andExpect(status().isNotFound());
    }

    @Test
    void getAssignmentDetails_WithSubmissionNotGraded_ShowsCorrectStatus() throws Exception {
        StudentSubmissionStatus status = StudentSubmissionStatus.builder()
                .submitted(true)
                .submissionId(100L)
                .marks(null)
                .graded(false)
                .validationResponse("Validation passed")
                .build();

        StudentAssignmentDetailResponse details = StudentAssignmentDetailResponse.builder()
                .assignmentId(ASSIGNMENT_ID)
                .courseId(COURSE_ID)
                .courseName("Test Course")
                .name("Test Assignment")
                .submissionStatus(status)
                .build();

        when(studentAssignmentService.getAssignmentDetails(ASSIGNMENT_ID, STUDENT_UID))
                .thenReturn(Optional.of(details));

        mockMvc.perform(get("/api/v1/student/courses/{courseId}/assignments/{assignmentId}", COURSE_ID, ASSIGNMENT_ID)
                        .with(mockUser(STUDENT_UID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.submissionStatus.submitted").value(true))
                .andExpect(jsonPath("$.submissionStatus.graded").value(false))
                .andExpect(jsonPath("$.submissionStatus.marks").doesNotExist())
                .andExpect(jsonPath("$.submissionStatus.validationResponse").value("Validation passed"));
    }
}
