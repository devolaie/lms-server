package ovh.devolaie.lms.api.instructor.submission.service;

import com.google.firebase.auth.FirebaseAuth;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ovh.devolaie.lms.database.dto.request.GradeSubmissionRequest;
import ovh.devolaie.lms.database.dto.response.SubmissionDetailResponse;
import ovh.devolaie.lms.database.dto.response.SubmissionResponse;
import ovh.devolaie.lms.database.dto.response.SubmissionStatsResponse;
import ovh.devolaie.lms.database.entity.Assignment;
import ovh.devolaie.lms.database.entity.Course;
import ovh.devolaie.lms.database.entity.Submission;
import ovh.devolaie.lms.database.entity.User;
import ovh.devolaie.lms.database.repository.AssignmentRepository;
import ovh.devolaie.lms.database.repository.CourseRepository;
import ovh.devolaie.lms.database.repository.SubmissionRepository;
import ovh.devolaie.lms.database.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class SubmissionServiceTest {
    @Mock
    private FirebaseAuth firebaseAuth;

    @Mock
    private SubmissionRepository submissionRepository;

    @Mock
    private AssignmentRepository assignmentRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private CourseRepository courseRepository;

    @InjectMocks
    private SubmissionService submissionService;

    private String instructorUid;
    private String studentUid;
    private Long courseId;
    private Long assignmentId;
    private Long submissionId;

    private Course mockCourse;
    private Assignment mockAssignment;
    private User mockStudent;
    private Submission mockSubmission;

    @BeforeEach
    void setup() {
        instructorUid = "instructor-uid-123";
        studentUid = "student-uid-456";
        courseId = 1L;
        assignmentId = 10L;
        submissionId = 100L;

        mockCourse = Course.builder()
                .courseId(courseId)
                .instructorUid(instructorUid)
                .name("Test Course")
                .description("Test Description")
                .build();

        mockAssignment = Assignment.builder()
                .assignmentId(assignmentId)
                .courseId(courseId)
                .name("Test Assignment")
                .description("Assignment Description")
                .build();

        mockStudent = User.builder()
                .uid(studentUid)
                .firstName("John")
                .lastName("Student")
                .build();

        mockSubmission = Submission.builder()
                .submissionId(submissionId)
                .assignmentId(assignmentId)
                .userUid(studentUid)
                .submittedData("Student's work")
                .marks(null)
                .submittedAt(LocalDateTime.now())
                .build();
    }

    @Test
    void getSubmissionsForAssignment_WhenInstructorOwnsAssignment_ReturnsSubmissions() {
        when(assignmentRepository.findByAssignmentIdAndInstructorUid(assignmentId, instructorUid))
                .thenReturn(Optional.of(mockAssignment));
        when(submissionRepository.findByAssignmentId(assignmentId))
                .thenReturn(List.of(mockSubmission));
        when(userRepository.findByUid(studentUid))
                .thenReturn(Optional.of(mockStudent));

        List<SubmissionResponse> responses = submissionService
                .getSubmissionsForAssignment(assignmentId, instructorUid);

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).getSubmissionId()).isEqualTo(submissionId);
        assertThat(responses.get(0).getUserUid()).isEqualTo(studentUid);
        assertThat(responses.get(0).getFirstName()).isEqualTo("John");
        assertThat(responses.get(0).getLastName()).isEqualTo("Student");
        assertThat(responses.get(0).isGraded()).isFalse();

        verify(assignmentRepository).findByAssignmentIdAndInstructorUid(assignmentId, instructorUid);
        verify(submissionRepository).findByAssignmentId(assignmentId);
        verify(userRepository).findByUid(studentUid);
    }

    @Test
    void getSubmissionsForAssignment_WhenInstructorDoesNotOwnAssignment_ReturnsEmptyList() {
        when(assignmentRepository.findByAssignmentIdAndInstructorUid(assignmentId, instructorUid))
                .thenReturn(Optional.empty());

        List<SubmissionResponse> responses = submissionService
                .getSubmissionsForAssignment(assignmentId, instructorUid);

        assertThat(responses).isEmpty();

        verify(assignmentRepository).findByAssignmentIdAndInstructorUid(assignmentId, instructorUid);
        verify(submissionRepository, never()).findByAssignmentId(any());
    }

    @Test
    void getSubmissionsForAssignment_WithMultipleSubmissions_ReturnsAll() {
        User student2 = User.builder()
                .uid("student-uid-789")
                .firstName("Jane")
                .lastName("Doe")
                .build();

        Submission submission2 = Submission.builder()
                .submissionId(101L)
                .assignmentId(assignmentId)
                .userUid("student-uid-789")
                .submittedData("Student 2's work")
                .marks(85)
                .submittedAt(LocalDateTime.now())
                .build();

        when(assignmentRepository.findByAssignmentIdAndInstructorUid(assignmentId, instructorUid))
                .thenReturn(Optional.of(mockAssignment));
        when(submissionRepository.findByAssignmentId(assignmentId))
                .thenReturn(List.of(mockSubmission, submission2));
        when(userRepository.findByUid(studentUid))
                .thenReturn(Optional.of(mockStudent));
        when(userRepository.findByUid("student-uid-789"))
                .thenReturn(Optional.of(student2));

        List<SubmissionResponse> responses = submissionService
                .getSubmissionsForAssignment(assignmentId, instructorUid);

        assertThat(responses).hasSize(2);
        assertThat(responses.get(0).isGraded()).isFalse();
        assertThat(responses.get(1).isGraded()).isTrue();
        assertThat(responses.get(1).getMarks()).isEqualTo(85);
    }

    @Test
    void getSubmissionsForAssignment_WhenUserNotFoundInDatabase_FiltersOutInvalidSubmission() {
        when(assignmentRepository.findByAssignmentIdAndInstructorUid(assignmentId, instructorUid))
                .thenReturn(Optional.of(mockAssignment));
        when(submissionRepository.findByAssignmentId(assignmentId))
                .thenReturn(List.of(mockSubmission));
        when(userRepository.findByUid(studentUid))
                .thenReturn(Optional.empty());

        List<SubmissionResponse> responses = submissionService
                .getSubmissionsForAssignment(assignmentId, instructorUid);

        assertThat(responses).isEmpty();
    }

    @Test
    void getSubmissionsForAssignment_WithNoSubmissions_ReturnsEmptyList() {
        when(assignmentRepository.findByAssignmentIdAndInstructorUid(assignmentId, instructorUid))
                .thenReturn(Optional.of(mockAssignment));
        when(submissionRepository.findByAssignmentId(assignmentId))
                .thenReturn(List.of());

        List<SubmissionResponse> responses = submissionService
                .getSubmissionsForAssignment(assignmentId, instructorUid);

        assertThat(responses).isEmpty();

        verify(userRepository, never()).findByUid(any());
    }

    @Test
    void getSubmission_WhenSubmissionExists_ReturnsDetailedResponse() {
        when(submissionRepository.findBySubmissionIdAndInstructorUid(submissionId, instructorUid))
                .thenReturn(Optional.of(mockSubmission));
        when(userRepository.findByUid(studentUid))
                .thenReturn(Optional.of(mockStudent));
        when(assignmentRepository.findById(assignmentId))
                .thenReturn(Optional.of(mockAssignment));

        Optional<SubmissionDetailResponse> response = submissionService
                .getSubmission(submissionId, instructorUid);

        assertThat(response).isPresent();
        assertThat(response.get().getSubmissionId()).isEqualTo(submissionId);
        assertThat(response.get().getAssignmentId()).isEqualTo(assignmentId);
        assertThat(response.get().getAssignmentName()).isEqualTo("Test Assignment");
        assertThat(response.get().getUserUid()).isEqualTo(studentUid);
        assertThat(response.get().getFirstName()).isEqualTo("John");
        assertThat(response.get().getLastName()).isEqualTo("Student");
        assertThat(response.get().getSubmittedData()).isEqualTo("Student's work");
        assertThat(response.get().isGraded()).isFalse();

        verify(submissionRepository).findBySubmissionIdAndInstructorUid(submissionId, instructorUid);
        verify(userRepository).findByUid(studentUid);
        verify(assignmentRepository).findById(assignmentId);
    }

    @Test
    void getSubmission_WhenInstructorDoesNotOwnCourse_ReturnsEmpty() {
        when(submissionRepository.findBySubmissionIdAndInstructorUid(submissionId, instructorUid))
                .thenReturn(Optional.empty());

        Optional<SubmissionDetailResponse> response = submissionService
                .getSubmission(submissionId, instructorUid);

        assertThat(response).isEmpty();

        verify(submissionRepository).findBySubmissionIdAndInstructorUid(submissionId, instructorUid);
        verify(userRepository, never()).findByUid(any());
        verify(assignmentRepository, never()).findById(any());
    }

    @Test
    void getSubmission_WhenUserNotFound_ReturnsEmpty() {
        when(submissionRepository.findBySubmissionIdAndInstructorUid(submissionId, instructorUid))
                .thenReturn(Optional.of(mockSubmission));
        when(userRepository.findByUid(studentUid))
                .thenReturn(Optional.empty());

        Optional<SubmissionDetailResponse> response = submissionService
                .getSubmission(submissionId, instructorUid);

        assertThat(response).isEmpty();
    }

    @Test
    void getSubmission_WhenAssignmentNotFound_ReturnsEmpty() {
        when(submissionRepository.findBySubmissionIdAndInstructorUid(submissionId, instructorUid))
                .thenReturn(Optional.of(mockSubmission));
        when(userRepository.findByUid(studentUid))
                .thenReturn(Optional.of(mockStudent));
        when(assignmentRepository.findById(assignmentId))
                .thenReturn(Optional.empty());

        Optional<SubmissionDetailResponse> response = submissionService
                .getSubmission(submissionId, instructorUid);

        assertThat(response).isEmpty();
    }

    @Test
    void getSubmission_WithGradedSubmission_ShowsGradedStatus() {
        mockSubmission.setMarks(92);
        mockSubmission.setValidationResponse("Excellent work!");

        when(submissionRepository.findBySubmissionIdAndInstructorUid(submissionId, instructorUid))
                .thenReturn(Optional.of(mockSubmission));
        when(userRepository.findByUid(studentUid))
                .thenReturn(Optional.of(mockStudent));
        when(assignmentRepository.findById(assignmentId))
                .thenReturn(Optional.of(mockAssignment));

        Optional<SubmissionDetailResponse> response = submissionService
                .getSubmission(submissionId, instructorUid);

        assertThat(response).isPresent();
        assertThat(response.get().isGraded()).isTrue();
        assertThat(response.get().getMarks()).isEqualTo(92);
        assertThat(response.get().getValidationResponse()).isEqualTo("Excellent work!");
    }

    @Test
    void gradeSubmission_WithValidData_Success() {
        GradeSubmissionRequest request = GradeSubmissionRequest.builder()
                .marks(85)
                .validationResponse("Good work!")
                .build();

        when(submissionRepository.findBySubmissionIdAndInstructorUid(submissionId, instructorUid))
                .thenReturn(Optional.of(mockSubmission));
        when(submissionRepository.save(any(Submission.class)))
                .thenReturn(mockSubmission);
        when(userRepository.findByUid(studentUid))
                .thenReturn(Optional.of(mockStudent));

        Optional<SubmissionResponse> response = submissionService
                .gradeSubmission(submissionId, instructorUid, request);

        assertThat(response).isPresent();
        assertThat(response.get().getMarks()).isEqualTo(85);
        assertThat(response.get().isGraded()).isTrue();

        verify(submissionRepository).save(argThat(submission ->
                submission.getMarks() == 85 &&
                        "Good work!".equals(submission.getValidationResponse())));
    }

    @Test
    void gradeSubmission_WithoutValidationResponse_OnlyUpdatesMarks() {
        GradeSubmissionRequest request = GradeSubmissionRequest.builder()
                .marks(75)
                .build();

        when(submissionRepository.findBySubmissionIdAndInstructorUid(submissionId, instructorUid))
                .thenReturn(Optional.of(mockSubmission));
        when(submissionRepository.save(any(Submission.class)))
                .thenReturn(mockSubmission);
        when(userRepository.findByUid(studentUid))
                .thenReturn(Optional.of(mockStudent));

        Optional<SubmissionResponse> response = submissionService
                .gradeSubmission(submissionId, instructorUid, request);

        assertThat(response).isPresent();

        verify(submissionRepository).save(argThat(submission ->
                submission.getMarks() == 75));
    }

    @Test
    void gradeSubmission_WhenInstructorDoesNotOwnCourse_ReturnsEmpty() {
        GradeSubmissionRequest request = GradeSubmissionRequest.builder()
                .marks(85)
                .build();

        when(submissionRepository.findBySubmissionIdAndInstructorUid(submissionId, instructorUid))
                .thenReturn(Optional.empty());

        Optional<SubmissionResponse> response = submissionService
                .gradeSubmission(submissionId, instructorUid, request);

        assertThat(response).isEmpty();

        verify(submissionRepository, never()).save(any());
    }

    @Test
    void gradeSubmission_WhenUserNotFound_ReturnsEmpty() {
        GradeSubmissionRequest request = GradeSubmissionRequest.builder()
                .marks(85)
                .build();

        when(submissionRepository.findBySubmissionIdAndInstructorUid(submissionId, instructorUid))
                .thenReturn(Optional.of(mockSubmission));
        when(submissionRepository.save(any(Submission.class)))
                .thenReturn(mockSubmission);
        when(userRepository.findByUid(studentUid))
                .thenReturn(Optional.empty());

        Optional<SubmissionResponse> response = submissionService
                .gradeSubmission(submissionId, instructorUid, request);

        assertThat(response).isEmpty();
    }

    @Test
    void gradeSubmission_RegradesExistingSubmission_UpdatesMarks() {
        mockSubmission.setMarks(70);
        mockSubmission.setValidationResponse("Needs improvement");

        GradeSubmissionRequest request = GradeSubmissionRequest.builder()
                .marks(90)
                .validationResponse("Much better!")
                .build();

        when(submissionRepository.findBySubmissionIdAndInstructorUid(submissionId, instructorUid))
                .thenReturn(Optional.of(mockSubmission));
        when(submissionRepository.save(any(Submission.class)))
                .thenReturn(mockSubmission);
        when(userRepository.findByUid(studentUid))
                .thenReturn(Optional.of(mockStudent));

        Optional<SubmissionResponse> response = submissionService
                .gradeSubmission(submissionId, instructorUid, request);

        assertThat(response).isPresent();

        verify(submissionRepository).save(argThat(submission ->
                submission.getMarks() == 90 &&
                        "Much better!".equals(submission.getValidationResponse())));
    }

    @Test
    void gradeSubmission_WithZeroMarks_AcceptsValidScore() {
        GradeSubmissionRequest request = GradeSubmissionRequest.builder()
                .marks(0)
                .validationResponse("Incomplete submission")
                .build();

        when(submissionRepository.findBySubmissionIdAndInstructorUid(submissionId, instructorUid))
                .thenReturn(Optional.of(mockSubmission));
        when(submissionRepository.save(any(Submission.class)))
                .thenReturn(mockSubmission);
        when(userRepository.findByUid(studentUid))
                .thenReturn(Optional.of(mockStudent));

        Optional<SubmissionResponse> response = submissionService
                .gradeSubmission(submissionId, instructorUid, request);

        assertThat(response).isPresent();

        verify(submissionRepository).save(argThat(submission ->
                submission.getMarks() == 0));
    }

    @Test
    void gradeSubmission_WithPerfectScore_AcceptsValidScore() {
        GradeSubmissionRequest request = GradeSubmissionRequest.builder()
                .marks(100)
                .validationResponse("Perfect!")
                .build();

        when(submissionRepository.findBySubmissionIdAndInstructorUid(submissionId, instructorUid))
                .thenReturn(Optional.of(mockSubmission));
        when(submissionRepository.save(any(Submission.class)))
                .thenReturn(mockSubmission);
        when(userRepository.findByUid(studentUid))
                .thenReturn(Optional.of(mockStudent));

        Optional<SubmissionResponse> response = submissionService
                .gradeSubmission(submissionId, instructorUid, request);

        assertThat(response).isPresent();

        verify(submissionRepository).save(argThat(submission ->
                submission.getMarks() == 100));
    }

    @Test
    void getSubmissionStats_WithMixedGradedAndUngraded_ReturnsCorrectStats() {
        Submission graded1 = Submission.builder()
                .submissionId(100L)
                .assignmentId(assignmentId)
                .userUid("student-1")
                .marks(85)
                .build();

        Submission graded2 = Submission.builder()
                .submissionId(101L)
                .assignmentId(assignmentId)
                .userUid("student-2")
                .marks(92)
                .build();

        Submission ungraded = Submission.builder()
                .submissionId(102L)
                .assignmentId(assignmentId)
                .userUid("student-3")
                .marks(null)
                .build();

        when(assignmentRepository.findByAssignmentIdAndInstructorUid(assignmentId, instructorUid))
                .thenReturn(Optional.of(mockAssignment));
        when(submissionRepository.findByAssignmentId(assignmentId))
                .thenReturn(List.of(graded1, graded2, ungraded));

        Optional<SubmissionStatsResponse> stats = submissionService
                .getSubmissionStats(assignmentId, instructorUid);

        assertThat(stats).isPresent();
        assertThat(stats.get().getTotalSubmissions()).isEqualTo(3);
        assertThat(stats.get().getGradedSubmissions()).isEqualTo(2);
        assertThat(stats.get().getUngradedSubmissions()).isEqualTo(1);
        assertThat(stats.get().getAverageMarks()).isEqualTo(88.5);
    }

    @Test
    void getSubmissionStats_WithNoSubmissions_ReturnsZeroStats() {
        when(assignmentRepository.findByAssignmentIdAndInstructorUid(assignmentId, instructorUid))
                .thenReturn(Optional.of(mockAssignment));
        when(submissionRepository.findByAssignmentId(assignmentId))
                .thenReturn(List.of());

        Optional<SubmissionStatsResponse> stats = submissionService
                .getSubmissionStats(assignmentId, instructorUid);

        assertThat(stats).isPresent();
        assertThat(stats.get().getTotalSubmissions()).isEqualTo(0);
        assertThat(stats.get().getGradedSubmissions()).isEqualTo(0);
        assertThat(stats.get().getUngradedSubmissions()).isEqualTo(0);
        assertThat(stats.get().getAverageMarks()).isEqualTo(0.0);
    }

    @Test
    void getSubmissionStats_WithOnlyUngradedSubmissions_ReturnsZeroAverage() {
        Submission ungraded1 = Submission.builder()
                .submissionId(100L)
                .assignmentId(assignmentId)
                .userUid("student-1")
                .marks(null)
                .build();

        Submission ungraded2 = Submission.builder()
                .submissionId(101L)
                .assignmentId(assignmentId)
                .userUid("student-2")
                .marks(null)
                .build();

        when(assignmentRepository.findByAssignmentIdAndInstructorUid(assignmentId, instructorUid))
                .thenReturn(Optional.of(mockAssignment));
        when(submissionRepository.findByAssignmentId(assignmentId))
                .thenReturn(List.of(ungraded1, ungraded2));

        Optional<SubmissionStatsResponse> stats = submissionService
                .getSubmissionStats(assignmentId, instructorUid);

        assertThat(stats).isPresent();
        assertThat(stats.get().getTotalSubmissions()).isEqualTo(2);
        assertThat(stats.get().getGradedSubmissions()).isEqualTo(0);
        assertThat(stats.get().getUngradedSubmissions()).isEqualTo(2);
        assertThat(stats.get().getAverageMarks()).isEqualTo(0.0);
    }

    @Test
    void getSubmissionStats_WhenInstructorDoesNotOwnAssignment_ReturnsEmpty() {
        when(assignmentRepository.findByAssignmentIdAndInstructorUid(assignmentId, instructorUid))
                .thenReturn(Optional.empty());

        Optional<SubmissionStatsResponse> stats = submissionService
                .getSubmissionStats(assignmentId, instructorUid);

        assertThat(stats).isEmpty();

        verify(submissionRepository, never()).findByAssignmentId(any());
    }

    @Test
    void getSubmissionStats_WithAllGradedSubmissions_CalculatesCorrectAverage() {
        Submission graded1 = Submission.builder()
                .submissionId(100L)
                .assignmentId(assignmentId)
                .userUid("student-1")
                .marks(70)
                .build();

        Submission graded2 = Submission.builder()
                .submissionId(101L)
                .assignmentId(assignmentId)
                .userUid("student-2")
                .marks(80)
                .build();

        Submission graded3 = Submission.builder()
                .submissionId(102L)
                .assignmentId(assignmentId)
                .userUid("student-3")
                .marks(90)
                .build();

        when(assignmentRepository.findByAssignmentIdAndInstructorUid(assignmentId, instructorUid))
                .thenReturn(Optional.of(mockAssignment));
        when(submissionRepository.findByAssignmentId(assignmentId))
                .thenReturn(List.of(graded1, graded2, graded3));

        Optional<SubmissionStatsResponse> stats = submissionService
                .getSubmissionStats(assignmentId, instructorUid);

        assertThat(stats).isPresent();
        assertThat(stats.get().getTotalSubmissions()).isEqualTo(3);
        assertThat(stats.get().getGradedSubmissions()).isEqualTo(3);
        assertThat(stats.get().getUngradedSubmissions()).isEqualTo(0);
        assertThat(stats.get().getAverageMarks()).isEqualTo(80.0);
    }
}
