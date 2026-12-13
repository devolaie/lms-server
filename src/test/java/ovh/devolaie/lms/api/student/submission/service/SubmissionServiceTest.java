package ovh.devolaie.lms.api.student.submission.service;

import com.google.firebase.auth.FirebaseAuth;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ovh.devolaie.lms.database.dto.request.CreateSubmissionRequest;
import ovh.devolaie.lms.database.dto.request.UpdateSubmissionRequest;
import ovh.devolaie.lms.database.dto.response.DeleteSubmissionResponse;
import ovh.devolaie.lms.database.dto.response.StudentSubmissionResponse;
import ovh.devolaie.lms.database.entity.Assignment;
import ovh.devolaie.lms.database.entity.Submission;
import ovh.devolaie.lms.database.repository.AssignmentRepository;
import ovh.devolaie.lms.database.repository.EnrollmentRepository;
import ovh.devolaie.lms.database.repository.SubmissionRepository;
import ovh.devolaie.lms.grpc.service.GrpcService;
import ovh.devolaie.lms.grpc.service.ValidationResult;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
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
    private EnrollmentRepository enrollmentRepository;

    @Mock
    private GrpcService grpcValidationService;

    @InjectMocks
    private StudentSubmissionService studentSubmissionService;

    private String studentUid;
    private Long courseId;
    private Long assignmentId;
    private Long submissionId;
    private Assignment mockAssignment;
    private Submission mockSubmission;

    @BeforeEach
    void setup() {
        studentUid = "student-uid-123";
        courseId = 1L;
        assignmentId = 10L;
        submissionId = 100L;

        mockAssignment = Assignment.builder()
                .assignmentId(assignmentId)
                .courseId(courseId)
                .name("Test Assignment")
                .description("Assignment Description")
                .sim("test-service")
                .inputData("input")
                .outputData("output")
                .build();

        mockSubmission = Submission.builder()
                .submissionId(submissionId)
                .assignmentId(assignmentId)
                .userUid(studentUid)
                .submittedData("Student work")
                .validationResponse("Validation passed")
                .submittedAt(LocalDateTime.now())
                .build();
    }

    @Test
    void submitAssignment_WithValidData_Success() {
        CreateSubmissionRequest request = CreateSubmissionRequest.builder()
                .assignmentId(assignmentId)
                .submittedData("My solution")
                .build();

        ValidationResult validationResult = ValidationResult.success("All tests passed");

        when(assignmentRepository.findById(assignmentId))
                .thenReturn(Optional.of(mockAssignment));
        when(enrollmentRepository.existsByCourseIdAndUserUid(courseId, studentUid))
                .thenReturn(true);
        when(submissionRepository.existsByAssignmentIdAndUserUid(assignmentId, studentUid))
                .thenReturn(false);
        when(grpcValidationService.validate(eq("test-service"), any(), any(), any()))
                .thenReturn(validationResult);
        when(submissionRepository.save(any(Submission.class)))
                .thenReturn(mockSubmission);

        Optional<StudentSubmissionResponse> result = studentSubmissionService
                .submitAssignment(studentUid, request);

        assertThat(result).isPresent();
        assertThat(result.get().getSubmissionId()).isEqualTo(submissionId);
        assertThat(result.get().getAssignmentName()).isEqualTo("Test Assignment");
        assertThat(result.get().isValidated()).isTrue();

        verify(grpcValidationService).validate(
                eq("test-service"),
                eq("My solution"),
                eq("input"),
                eq("output"));
        verify(submissionRepository).save(argThat(submission ->
                submission.getAssignmentId().equals(assignmentId) &&
                        submission.getUserUid().equals(studentUid) &&
                        submission.getSubmittedData().equals("My solution") &&
                        submission.getValidationResponse().equals("All tests passed")));
    }

    @Test
    void submitAssignment_WhenAssignmentNotFound_ReturnsEmpty() {
        CreateSubmissionRequest request = CreateSubmissionRequest.builder()
                .assignmentId(assignmentId)
                .submittedData("My solution")
                .build();

        when(assignmentRepository.findById(assignmentId))
                .thenReturn(Optional.empty());

        Optional<StudentSubmissionResponse> result = studentSubmissionService
                .submitAssignment(studentUid, request);

        assertThat(result).isEmpty();
        verify(grpcValidationService, never()).validate(any(), any(), any(), any());
        verify(submissionRepository, never()).save(any());
    }

    @Test
    void submitAssignment_WhenNotEnrolled_ReturnsEmpty() {
        CreateSubmissionRequest request = CreateSubmissionRequest.builder()
                .assignmentId(assignmentId)
                .submittedData("My solution")
                .build();

        when(assignmentRepository.findById(assignmentId))
                .thenReturn(Optional.of(mockAssignment));
        when(enrollmentRepository.existsByCourseIdAndUserUid(courseId, studentUid))
                .thenReturn(false);

        Optional<StudentSubmissionResponse> result = studentSubmissionService
                .submitAssignment(studentUid, request);

        assertThat(result).isEmpty();
        verify(grpcValidationService, never()).validate(any(), any(), any(), any());
        verify(submissionRepository, never()).save(any());
    }

    @Test
    void submitAssignment_WhenSubmissionExists_ReturnsEmpty() {
        CreateSubmissionRequest request = CreateSubmissionRequest.builder()
                .assignmentId(assignmentId)
                .submittedData("My solution")
                .build();

        when(assignmentRepository.findById(assignmentId))
                .thenReturn(Optional.of(mockAssignment));
        when(enrollmentRepository.existsByCourseIdAndUserUid(courseId, studentUid))
                .thenReturn(true);
        when(submissionRepository.existsByAssignmentIdAndUserUid(assignmentId, studentUid))
                .thenReturn(true);

        Optional<StudentSubmissionResponse> result = studentSubmissionService
                .submitAssignment(studentUid, request);

        assertThat(result).isEmpty();
        verify(submissionRepository, never()).save(any());
    }

    @Test
    void submitAssignment_WithNoValidationService_StillCreatesSubmission() {
        mockAssignment.setSim(null);
        CreateSubmissionRequest request = CreateSubmissionRequest.builder()
                .assignmentId(assignmentId)
                .submittedData("My solution")
                .build();

        ValidationResult validationResult = ValidationResult.noValidation();

        when(assignmentRepository.findById(assignmentId))
                .thenReturn(Optional.of(mockAssignment));
        when(enrollmentRepository.existsByCourseIdAndUserUid(courseId, studentUid))
                .thenReturn(true);
        when(submissionRepository.existsByAssignmentIdAndUserUid(assignmentId, studentUid))
                .thenReturn(false);
        when(submissionRepository.save(any(Submission.class)))
                .thenReturn(mockSubmission);

        Optional<StudentSubmissionResponse> result = studentSubmissionService
                .submitAssignment(studentUid, request);

        assertThat(result).isPresent();
        verify(submissionRepository).save(any());
    }

    @Test
    void submitAssignment_WhenValidationFails_StillCreatesSubmission() {
        CreateSubmissionRequest request = CreateSubmissionRequest.builder()
                .assignmentId(assignmentId)
                .submittedData("Bad solution")
                .build();

        ValidationResult validationResult = ValidationResult.error("Tests failed");

        when(assignmentRepository.findById(assignmentId))
                .thenReturn(Optional.of(mockAssignment));
        when(enrollmentRepository.existsByCourseIdAndUserUid(courseId, studentUid))
                .thenReturn(true);
        when(submissionRepository.existsByAssignmentIdAndUserUid(assignmentId, studentUid))
                .thenReturn(false);
        when(grpcValidationService.validate(any(), any(), any(), any()))
                .thenReturn(validationResult);
        when(submissionRepository.save(any(Submission.class)))
                .thenReturn(mockSubmission);

        Optional<StudentSubmissionResponse> result = studentSubmissionService
                .submitAssignment(studentUid, request);

        assertThat(result).isPresent();
        verify(submissionRepository).save(argThat(submission ->
                submission.getValidationResponse().contains("Tests failed")));
    }

    @Test
    void updateSubmission_WithValidData_Success() {
        UpdateSubmissionRequest request = UpdateSubmissionRequest.builder()
                .submittedData("Updated solution")
                .build();

        ValidationResult validationResult = ValidationResult.success("All tests passed");

        mockSubmission.setMarks(85);

        when(submissionRepository.findById(submissionId))
                .thenReturn(Optional.of(mockSubmission));
        when(assignmentRepository.findById(assignmentId))
                .thenReturn(Optional.of(mockAssignment));
        when(grpcValidationService.validate(any(), any(), any(), any()))
                .thenReturn(validationResult);
        when(submissionRepository.save(any(Submission.class)))
                .thenReturn(mockSubmission);

        Optional<StudentSubmissionResponse> result = studentSubmissionService
                .updateSubmission(submissionId, studentUid, request);

        assertThat(result).isPresent();

        verify(grpcValidationService).validate(
                eq("test-service"),
                eq("Updated solution"),
                eq("input"),
                eq("output"));
        verify(submissionRepository).save(argThat(submission ->
                submission.getSubmittedData().equals("Updated solution") &&
                        submission.getMarks() == null));
    }

    @Test
    void updateSubmission_WhenNotOwner_ReturnsEmpty() {
        UpdateSubmissionRequest request = UpdateSubmissionRequest.builder()
                .submittedData("Updated solution")
                .build();

        mockSubmission.setUserUid("different-student");

        when(submissionRepository.findById(submissionId))
                .thenReturn(Optional.of(mockSubmission));

        Optional<StudentSubmissionResponse> result = studentSubmissionService
                .updateSubmission(submissionId, studentUid, request);

        assertThat(result).isEmpty();
        verify(submissionRepository, never()).save(any());
    }

    @Test
    void updateSubmission_WhenSubmissionNotFound_ReturnsEmpty() {
        UpdateSubmissionRequest request = UpdateSubmissionRequest.builder()
                .submittedData("Updated solution")
                .build();

        when(submissionRepository.findById(submissionId))
                .thenReturn(Optional.empty());

        Optional<StudentSubmissionResponse> result = studentSubmissionService
                .updateSubmission(submissionId, studentUid, request);

        assertThat(result).isEmpty();
    }

    @Test
    void updateSubmission_ClearsInstructorGrade() {
        UpdateSubmissionRequest request = UpdateSubmissionRequest.builder()
                .submittedData("Updated solution")
                .build();

        mockSubmission.setMarks(90);

        ValidationResult validationResult = ValidationResult.success("Passed");

        when(submissionRepository.findById(submissionId))
                .thenReturn(Optional.of(mockSubmission));
        when(assignmentRepository.findById(assignmentId))
                .thenReturn(Optional.of(mockAssignment));
        when(grpcValidationService.validate(any(), any(), any(), any()))
                .thenReturn(validationResult);
        when(submissionRepository.save(any(Submission.class)))
                .thenReturn(mockSubmission);

        studentSubmissionService.updateSubmission(submissionId, studentUid, request);

        verify(submissionRepository).save(argThat(submission ->
                submission.getMarks() == null));
    }

    @Test
    void deleteSubmission_WhenOwner_Success() {
        when(submissionRepository.findById(submissionId))
                .thenReturn(Optional.of(mockSubmission));
        doNothing().when(submissionRepository).delete(any());

        Optional<DeleteSubmissionResponse> result = studentSubmissionService
                .deleteSubmission(submissionId, studentUid);

        assertThat(result).isPresent();
        assertThat(result.get().getAssignmentId()).isEqualTo(assignmentId);

        verify(submissionRepository).delete(mockSubmission);
    }

    @Test
    void deleteSubmission_WhenNotOwner_ReturnsEmpty() {
        mockSubmission.setUserUid("different-student");

        when(submissionRepository.findById(submissionId))
                .thenReturn(Optional.of(mockSubmission));

        Optional<DeleteSubmissionResponse> result = studentSubmissionService
                .deleteSubmission(submissionId, studentUid);

        assertThat(result).isEmpty();
        verify(submissionRepository, never()).delete(any());
    }

    @Test
    void deleteSubmission_WhenNotFound_ReturnsEmpty() {
        when(submissionRepository.findById(submissionId))
                .thenReturn(Optional.empty());

        Optional<DeleteSubmissionResponse> result = studentSubmissionService
                .deleteSubmission(submissionId, studentUid);

        assertThat(result).isEmpty();
    }

    @Test
    void getMySubmission_WhenExists_ReturnsSubmission() {
        when(submissionRepository.findByAssignmentIdAndUserUid(assignmentId, studentUid))
                .thenReturn(Optional.of(mockSubmission));
        when(assignmentRepository.findById(assignmentId))
                .thenReturn(Optional.of(mockAssignment));

        Optional<StudentSubmissionResponse> result = studentSubmissionService
                .getMySubmission(assignmentId, studentUid);

        assertThat(result).isPresent();
        assertThat(result.get().getSubmissionId()).isEqualTo(submissionId);
        assertThat(result.get().getAssignmentName()).isEqualTo("Test Assignment");
    }

    @Test
    void getMySubmission_WhenNotExists_ReturnsEmpty() {
        when(submissionRepository.findByAssignmentIdAndUserUid(assignmentId, studentUid))
                .thenReturn(Optional.empty());

        Optional<StudentSubmissionResponse> result = studentSubmissionService
                .getMySubmission(assignmentId, studentUid);

        assertThat(result).isEmpty();
    }
}
