package ovh.devolaie.lms.api.student.assignment.service;

import com.google.firebase.auth.FirebaseAuth;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ovh.devolaie.lms.database.dto.response.StudentAssignmentDetailResponse;
import ovh.devolaie.lms.database.dto.response.StudentAssignmentResponse;
import ovh.devolaie.lms.database.dto.response.StudentSubmissionStatus;
import ovh.devolaie.lms.database.entity.Assignment;
import ovh.devolaie.lms.database.entity.Course;
import ovh.devolaie.lms.database.entity.Submission;
import ovh.devolaie.lms.database.repository.AssignmentRepository;
import ovh.devolaie.lms.database.repository.CourseRepository;
import ovh.devolaie.lms.database.repository.EnrollmentRepository;
import ovh.devolaie.lms.database.repository.SubmissionRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class StudentAssignmentServiceTest {
    @Mock
    private FirebaseAuth firebaseAuth;

    @Mock
    private AssignmentRepository assignmentRepository;

    @Mock
    private CourseRepository courseRepository;

    @Mock
    private EnrollmentRepository enrollmentRepository;

    @Mock
    private SubmissionRepository submissionRepository;

    @InjectMocks
    private StudentAssignmentService studentAssignmentService;

    private String studentUid;
    private Long courseId;
    private Long assignmentId;
    private Course mockCourse;
    private Assignment mockAssignment;
    private Submission mockSubmission;

    @BeforeEach
    void setup() {
        studentUid = "student-uid-123";
        courseId = 1L;
        assignmentId = 10L;

        mockCourse = Course.builder()
                .courseId(courseId)
                .instructorUid("instructor-uid")
                .name("Test Course")
                .build();

        mockAssignment = Assignment.builder()
                .assignmentId(assignmentId)
                .courseId(courseId)
                .name("Test Assignment")
                .description("Assignment Description")
                .sim("test-service")
                .inputData("SHOULD_NOT_BE_VISIBLE")
                .outputData("SHOULD_NOT_BE_VISIBLE")
                .orderNum(1)
                .build();

        mockSubmission = Submission.builder()
                .submissionId(100L)
                .assignmentId(assignmentId)
                .userUid(studentUid)
                .submittedData("Student's work")
                .marks(85)
                .submittedAt(LocalDateTime.now())
                .validationResponse("Tests passed")
                .build();
    }

    @Test
    void getCourseAssignments_WhenEnrolled_ReturnsAssignments() {
        when(enrollmentRepository.existsByCourseIdAndUserUid(courseId, studentUid))
                .thenReturn(true);
        when(assignmentRepository.findByCourseIdOrderByOrderNum(courseId))
                .thenReturn(List.of(mockAssignment));
        when(submissionRepository.findByAssignmentIdAndUserUid(assignmentId, studentUid))
                .thenReturn(Optional.of(mockSubmission));

        List<StudentAssignmentResponse> result = studentAssignmentService
                .getCourseAssignments(courseId, studentUid);

        assertThat(result).hasSize(1);
        StudentAssignmentResponse response = result.get(0);
        assertThat(response.getAssignmentId()).isEqualTo(assignmentId);
        assertThat(response.getName()).isEqualTo("Test Assignment");
        assertThat(response.getDescription()).isEqualTo("Assignment Description");
        assertThat(response.getSim()).isEqualTo("test-service");
        assertThat(response.isHasSubmission()).isTrue();
        assertThat(response.getMarks()).isEqualTo(85);

        verify(enrollmentRepository).existsByCourseIdAndUserUid(courseId, studentUid);
        verify(assignmentRepository).findByCourseIdOrderByOrderNum(courseId);
    }

    @Test
    void getCourseAssignments_WhenNotEnrolled_ReturnsEmptyList() {
        when(enrollmentRepository.existsByCourseIdAndUserUid(courseId, studentUid))
                .thenReturn(false);

        List<StudentAssignmentResponse> result = studentAssignmentService
                .getCourseAssignments(courseId, studentUid);

        assertThat(result).isEmpty();

        verify(enrollmentRepository).existsByCourseIdAndUserUid(courseId, studentUid);
        verify(assignmentRepository, never()).findByCourseIdOrderByOrderNum(any());
    }

    @Test
    void getCourseAssignments_WithoutSubmission_ShowsNoSubmission() {
        when(enrollmentRepository.existsByCourseIdAndUserUid(courseId, studentUid))
                .thenReturn(true);
        when(assignmentRepository.findByCourseIdOrderByOrderNum(courseId))
                .thenReturn(List.of(mockAssignment));
        when(submissionRepository.findByAssignmentIdAndUserUid(assignmentId, studentUid))
                .thenReturn(Optional.empty());

        List<StudentAssignmentResponse> result = studentAssignmentService
                .getCourseAssignments(courseId, studentUid);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).isHasSubmission()).isFalse();
        assertThat(result.get(0).getMarks()).isNull();
    }

    @Test
    void getCourseAssignments_WithMultipleAssignments_ReturnsInOrder() {
        Assignment assignment1 = Assignment.builder()
                .assignmentId(1L)
                .courseId(courseId)
                .name("Assignment 1")
                .orderNum(1)
                .build();

        Assignment assignment2 = Assignment.builder()
                .assignmentId(2L)
                .courseId(courseId)
                .name("Assignment 2")
                .orderNum(2)
                .build();

        Assignment assignment3 = Assignment.builder()
                .assignmentId(3L)
                .courseId(courseId)
                .name("Assignment 3")
                .orderNum(3)
                .build();

        when(enrollmentRepository.existsByCourseIdAndUserUid(courseId, studentUid))
                .thenReturn(true);
        when(assignmentRepository.findByCourseIdOrderByOrderNum(courseId))
                .thenReturn(List.of(assignment1, assignment2, assignment3));
        when(submissionRepository.findByAssignmentIdAndUserUid(any(), eq(studentUid)))
                .thenReturn(Optional.empty());

        List<StudentAssignmentResponse> result = studentAssignmentService
                .getCourseAssignments(courseId, studentUid);

        assertThat(result).hasSize(3);
        assertThat(result.get(0).getOrderNum()).isEqualTo(1);
        assertThat(result.get(1).getOrderNum()).isEqualTo(2);
        assertThat(result.get(2).getOrderNum()).isEqualTo(3);
    }

    @Test
    void getCourseAssignments_WithPartialSubmissions_ShowsCorrectStatus() {
        Assignment assignment1 = Assignment.builder()
                .assignmentId(1L)
                .courseId(courseId)
                .name("Assignment 1")
                .build();

        Assignment assignment2 = Assignment.builder()
                .assignmentId(2L)
                .courseId(courseId)
                .name("Assignment 2")
                .build();

        Submission submission1 = Submission.builder()
                .assignmentId(1L)
                .userUid(studentUid)
                .marks(90)
                .build();

        when(enrollmentRepository.existsByCourseIdAndUserUid(courseId, studentUid))
                .thenReturn(true);
        when(assignmentRepository.findByCourseIdOrderByOrderNum(courseId))
                .thenReturn(List.of(assignment1, assignment2));
        when(submissionRepository.findByAssignmentIdAndUserUid(1L, studentUid))
                .thenReturn(Optional.of(submission1));
        when(submissionRepository.findByAssignmentIdAndUserUid(2L, studentUid))
                .thenReturn(Optional.empty());

        List<StudentAssignmentResponse> result = studentAssignmentService
                .getCourseAssignments(courseId, studentUid);

        assertThat(result).hasSize(2);
        assertThat(result.get(0).isHasSubmission()).isTrue();
        assertThat(result.get(0).getMarks()).isEqualTo(90);
        assertThat(result.get(1).isHasSubmission()).isFalse();
        assertThat(result.get(1).getMarks()).isNull();
    }

    @Test
    void getAssignmentDetails_WhenEnrolled_ReturnsDetails() {
        when(assignmentRepository.findById(assignmentId))
                .thenReturn(Optional.of(mockAssignment));
        when(enrollmentRepository.existsByCourseIdAndUserUid(courseId, studentUid))
                .thenReturn(true);
        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(mockCourse));
        when(submissionRepository.findByAssignmentIdAndUserUid(assignmentId, studentUid))
                .thenReturn(Optional.of(mockSubmission));

        Optional<StudentAssignmentDetailResponse> result = studentAssignmentService
                .getAssignmentDetails(assignmentId, studentUid);

        assertThat(result).isPresent();
        StudentAssignmentDetailResponse response = result.get();
        assertThat(response.getAssignmentId()).isEqualTo(assignmentId);
        assertThat(response.getName()).isEqualTo("Test Assignment");
        assertThat(response.getCourseName()).isEqualTo("Test Course");
        assertThat(response.getSubmissionStatus().isSubmitted()).isTrue();
        assertThat(response.getSubmissionStatus().getMarks()).isEqualTo(85);
        assertThat(response.getSubmissionStatus().isGraded()).isTrue();
    }

    @Test
    void getAssignmentDetails_WhenNotEnrolled_ReturnsEmpty() {
        when(assignmentRepository.findById(assignmentId))
                .thenReturn(Optional.of(mockAssignment));
        when(enrollmentRepository.existsByCourseIdAndUserUid(courseId, studentUid))
                .thenReturn(false);

        Optional<StudentAssignmentDetailResponse> result = studentAssignmentService
                .getAssignmentDetails(assignmentId, studentUid);

        assertThat(result).isEmpty();

        verify(courseRepository, never()).findById(any());
        verify(submissionRepository, never()).findByAssignmentIdAndUserUid(any(), any());
    }

    @Test
    void getAssignmentDetails_WhenAssignmentNotFound_ReturnsEmpty() {
        when(assignmentRepository.findById(assignmentId))
                .thenReturn(Optional.empty());

        Optional<StudentAssignmentDetailResponse> result = studentAssignmentService
                .getAssignmentDetails(assignmentId, studentUid);

        assertThat(result).isEmpty();
    }

    @Test
    void getAssignmentDetails_WithoutSubmission_ShowsNotSubmitted() {
        when(assignmentRepository.findById(assignmentId))
                .thenReturn(Optional.of(mockAssignment));
        when(enrollmentRepository.existsByCourseIdAndUserUid(courseId, studentUid))
                .thenReturn(true);
        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(mockCourse));
        when(submissionRepository.findByAssignmentIdAndUserUid(assignmentId, studentUid))
                .thenReturn(Optional.empty());

        Optional<StudentAssignmentDetailResponse> result = studentAssignmentService
                .getAssignmentDetails(assignmentId, studentUid);

        assertThat(result).isPresent();
        StudentSubmissionStatus status = result.get().getSubmissionStatus();
        assertThat(status.isSubmitted()).isFalse();
        assertThat(status.getSubmissionId()).isNull();
        assertThat(status.getMarks()).isNull();
        assertThat(status.isGraded()).isFalse();
    }

    @Test
    void getAssignmentDetails_WithSubmissionNotGraded_ShowsCorrectStatus() {
        mockSubmission.setMarks(null);

        when(assignmentRepository.findById(assignmentId))
                .thenReturn(Optional.of(mockAssignment));
        when(enrollmentRepository.existsByCourseIdAndUserUid(courseId, studentUid))
                .thenReturn(true);
        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(mockCourse));
        when(submissionRepository.findByAssignmentIdAndUserUid(assignmentId, studentUid))
                .thenReturn(Optional.of(mockSubmission));

        Optional<StudentAssignmentDetailResponse> result = studentAssignmentService
                .getAssignmentDetails(assignmentId, studentUid);

        assertThat(result).isPresent();
        StudentSubmissionStatus status = result.get().getSubmissionStatus();
        assertThat(status.isSubmitted()).isTrue();
        assertThat(status.isGraded()).isFalse();
        assertThat(status.getMarks()).isNull();
        assertThat(status.getValidationResponse()).isEqualTo("Tests passed");
    }

    @Test
    void canAccessAssignment_WhenEnrolled_ReturnsTrue() {
        when(assignmentRepository.findById(assignmentId))
                .thenReturn(Optional.of(mockAssignment));
        when(enrollmentRepository.existsByCourseIdAndUserUid(courseId, studentUid))
                .thenReturn(true);

        boolean result = studentAssignmentService.canAccessAssignment(assignmentId, studentUid);

        assertThat(result).isTrue();
    }

    @Test
    void canAccessAssignment_WhenNotEnrolled_ReturnsFalse() {
        when(assignmentRepository.findById(assignmentId))
                .thenReturn(Optional.of(mockAssignment));
        when(enrollmentRepository.existsByCourseIdAndUserUid(courseId, studentUid))
                .thenReturn(false);

        boolean result = studentAssignmentService.canAccessAssignment(assignmentId, studentUid);

        assertThat(result).isFalse();
    }

    @Test
    void canAccessAssignment_WhenAssignmentNotFound_ReturnsFalse() {
        when(assignmentRepository.findById(assignmentId))
                .thenReturn(Optional.empty());

        boolean result = studentAssignmentService.canAccessAssignment(assignmentId, studentUid);

        assertThat(result).isFalse();
    }
}
