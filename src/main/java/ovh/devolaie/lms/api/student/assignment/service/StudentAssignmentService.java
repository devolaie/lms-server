package ovh.devolaie.lms.api.student.assignment.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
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

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Profile("!repoTest & (studentAssignmentTest | default)")
@Service
@RequiredArgsConstructor
@Slf4j
public class StudentAssignmentService {
    private final AssignmentRepository assignmentRepository;
    private final CourseRepository courseRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final SubmissionRepository submissionRepository;

    @Transactional(readOnly = true)
    public List<StudentAssignmentResponse> getCourseAssignments(Long courseId, String studentUid) {
        log.debug("Fetching assignments for course {} by student {}", courseId, studentUid);

        if (!enrollmentRepository.existsByCourseIdAndUserUid(courseId, studentUid)) {
            log.warn("Student {} not enrolled in course {}", studentUid, courseId);
            return List.of();
        }

        List<Assignment> assignments = assignmentRepository.findByCourseIdOrderByOrderNum(courseId);

        return assignments.stream()
                .map(assignment -> {
                    Optional<Submission> submission = submissionRepository
                            .findByAssignmentIdAndUserUid(assignment.getAssignmentId(), studentUid);

                    boolean hasSubmission = submission.isPresent();
                    Integer marks = submission.map(Submission::getMarks).orElse(null);

                    return StudentAssignmentResponse.from(assignment, hasSubmission, marks);
                })
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Optional<StudentAssignmentDetailResponse> getAssignmentDetails(Long assignmentId, String studentUid) {
        log.debug("Fetching assignment {} for student {}", assignmentId, studentUid);

        return assignmentRepository.findById(assignmentId)
                .flatMap(assignment -> {
                    if (!enrollmentRepository.existsByCourseIdAndUserUid(
                            assignment.getCourseId(), studentUid)) {
                        log.warn("Student {} not enrolled in course {}",
                                studentUid, assignment.getCourseId());
                        return Optional.empty();
                    }

                    String courseName = courseRepository.findById(assignment.getCourseId())
                            .map(Course::getName)
                            .orElse("Unknown Course");

                    StudentSubmissionStatus status = getSubmissionStatus(assignmentId, studentUid);

                    return Optional.of(StudentAssignmentDetailResponse.from(
                            assignment, courseName, status));
                });
    }

    @Transactional(readOnly = true)
    public boolean canAccessAssignment(Long assignmentId, String studentUid) {
        return assignmentRepository.findById(assignmentId)
                .map(assignment -> enrollmentRepository.existsByCourseIdAndUserUid(
                        assignment.getCourseId(), studentUid))
                .orElse(false);
    }

    private StudentSubmissionStatus getSubmissionStatus(Long assignmentId, String studentUid) {
        Optional<Submission> submissionOpt = submissionRepository
                .findByAssignmentIdAndUserUid(assignmentId, studentUid);

        if (submissionOpt.isEmpty()) {
            return StudentSubmissionStatus.builder()
                    .submitted(false)
                    .graded(false)
                    .build();
        }

        Submission submission = submissionOpt.get();

        return StudentSubmissionStatus.builder()
                .submitted(true)
                .submissionId(submission.getSubmissionId())
                .submittedData(submission.getSubmittedData())
                .marks(submission.getMarks())
                .validationResponse(submission.getValidationResponse())
                .submittedAt(submission.getSubmittedAt())
                .graded(submission.getMarks() != null)
                .build();
    }
}
