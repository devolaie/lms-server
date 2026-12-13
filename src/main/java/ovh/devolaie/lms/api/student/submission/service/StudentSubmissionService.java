package ovh.devolaie.lms.api.student.submission.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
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

@Profile("!repoTest & (studentSubmissionTest | default)")
@Service
@RequiredArgsConstructor
@Slf4j
public class StudentSubmissionService {
    private final SubmissionRepository submissionRepository;
    private final AssignmentRepository assignmentRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final GrpcService grpcValidationService;

    @Transactional
    public Optional<StudentSubmissionResponse> submitAssignment(String studentUid, CreateSubmissionRequest request) {
        log.info("Student {} submitting assignment {}", studentUid, request.getAssignmentId());

        Optional<Assignment> assignmentOpt = assignmentRepository.findById(request.getAssignmentId());
        if (assignmentOpt.isEmpty()) {
            log.warn("Assignment {} not found", request.getAssignmentId());
            return Optional.empty();
        }

        Assignment assignment = assignmentOpt.get();

        if (!enrollmentRepository.existsByCourseIdAndUserUid(
                assignment.getCourseId(), studentUid)) {
            log.warn("Student {} not enrolled in course {}", studentUid, assignment.getCourseId());
            return Optional.empty();
        }

        if (submissionRepository.existsByAssignmentIdAndUserUid(
                request.getAssignmentId(), studentUid)) {
            log.warn("Submission already exists for assignment {} by student {}",
                    request.getAssignmentId(), studentUid);
            return Optional.empty();
        }

        ValidationResult validationResult = validateSubmission(
                assignment, request.getSubmittedData());

        Submission submission = Submission.builder()
                .assignmentId(request.getAssignmentId())
                .userUid(studentUid)
                .submittedData(request.getSubmittedData())
                .validationResponse(validationResult.getResponse())
                .marks(null)
                .build();

        Submission saved = submissionRepository.save(submission);
        log.info("Submission created with ID: {}", saved.getSubmissionId());

        return Optional.of(StudentSubmissionResponse.from(saved, assignment.getName()));
    }

    @Transactional
    public Optional<StudentSubmissionResponse> updateSubmission(Long submissionId, String studentUid, UpdateSubmissionRequest request) {
        log.info("Student {} updating submission {}", studentUid, submissionId);

        Optional<Submission> submissionOpt = submissionRepository.findById(submissionId);
        if (submissionOpt.isEmpty()) {
            log.warn("Submission {} not found", submissionId);
            return Optional.empty();
        }

        Submission submission = submissionOpt.get();

        if (!submission.getUserUid().equals(studentUid)) {
            log.warn("Student {} does not own submission {}", studentUid, submissionId);
            return Optional.empty();
        }

        Optional<Assignment> assignmentOpt = assignmentRepository.findById(
                submission.getAssignmentId());
        if (assignmentOpt.isEmpty()) {
            log.error("Assignment {} not found for submission {}",
                    submission.getAssignmentId(), submissionId);
            return Optional.empty();
        }

        Assignment assignment = assignmentOpt.get();

        ValidationResult validationResult = validateSubmission(
                assignment, request.getSubmittedData());

        submission.setSubmittedData(request.getSubmittedData());
        submission.setValidationResponse(validationResult.getResponse());

        submission.setMarks(null);
        submission.setSubmittedAt(LocalDateTime.now());

        Submission updated = submissionRepository.save(submission);
        log.info("Submission {} updated successfully", submissionId);

        return Optional.of(StudentSubmissionResponse.from(updated, assignment.getName()));
    }

    @Transactional
    public Optional<DeleteSubmissionResponse> deleteSubmission(Long submissionId, String studentUid) {
        log.info("Student {} deleting submission {}", studentUid, submissionId);

        Optional<Submission> submissionOpt = submissionRepository.findById(submissionId);
        if (submissionOpt.isEmpty()) {
            log.warn("Submission {} not found", submissionId);
            return Optional.empty();
        }

        Submission submission = submissionOpt.get();

        if (!submission.getUserUid().equals(studentUid)) {
            log.warn("Student {} does not own submission {}", studentUid, submissionId);
            return Optional.empty();
        }

        Long assignmentId = submission.getAssignmentId();

        submissionRepository.delete(submission);
        log.info("Submission {} deleted successfully", submissionId);

        return Optional.of(DeleteSubmissionResponse.success(assignmentId));
    }

    @Transactional(readOnly = true)
    public Optional<StudentSubmissionResponse> getMySubmission(Long assignmentId, String studentUid) {
        log.debug("Fetching submission for assignment {} by student {}",
                assignmentId, studentUid);

        return submissionRepository.findByAssignmentIdAndUserUid(assignmentId, studentUid)
                .flatMap(submission -> {

                    String assignmentName = assignmentRepository.findById(assignmentId)
                            .map(Assignment::getName)
                            .orElse("Unknown Assignment");

                    return Optional.of(StudentSubmissionResponse.from(submission, assignmentName));
                });
    }

    private ValidationResult validateSubmission(Assignment assignment, String submittedData) {
        String serviceName = assignment.getSim();

        if (serviceName == null || serviceName.isBlank()) {
            log.info("No validation service configured for assignment {}",
                    assignment.getAssignmentId());
            return ValidationResult.noValidation();
        }

        log.info("Validating submission with service: {}", serviceName);

        try {
            return grpcValidationService.validate(
                    serviceName,
                    submittedData,
                    assignment.getInputData(),
                    assignment.getOutputData()
            );
        } catch (Exception e) {
            log.error("Validation failed for service {}: {}", serviceName, e.getMessage(), e);
            return ValidationResult.error("Validation service unavailable");
        }
    }
}
