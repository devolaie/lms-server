package ovh.devolaie.lms.api.instructor.submission.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ovh.devolaie.lms.database.dto.request.GradeSubmissionRequest;
import ovh.devolaie.lms.database.dto.response.SubmissionDetailResponse;
import ovh.devolaie.lms.database.dto.response.SubmissionResponse;
import ovh.devolaie.lms.database.dto.response.SubmissionStatsResponse;
import ovh.devolaie.lms.database.entity.Assignment;
import ovh.devolaie.lms.database.entity.Submission;
import ovh.devolaie.lms.database.entity.User;
import ovh.devolaie.lms.database.repository.AssignmentRepository;
import ovh.devolaie.lms.database.repository.CourseRepository;
import ovh.devolaie.lms.database.repository.SubmissionRepository;
import ovh.devolaie.lms.database.repository.UserRepository;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Profile("!repoTest & (submissionTest | default)")
@Slf4j
public class SubmissionService {
    private final SubmissionRepository submissionRepository;
    private final AssignmentRepository assignmentRepository;
    private final UserRepository userRepository;
    private final CourseRepository courseRepository;

    @Transactional(readOnly = true)
    public List<SubmissionResponse> getSubmissionsForAssignment(Long assignmentId, String instructorUid) {
        log.debug("Fetching submissions for assignment {} by instructor {}", assignmentId, instructorUid);

        Optional<Assignment> assignment = assignmentRepository
                .findByAssignmentIdAndInstructorUid(assignmentId, instructorUid);

        if (assignment.isEmpty()) {
            log.warn("Instructor {} does not own assignment {}", instructorUid, assignmentId);
            return List.of();
        }

        List<Submission> submissions = submissionRepository.findByAssignmentId(assignmentId);

        return submissions.stream()
                .map(submission -> {
                    User user = userRepository.findByUid(submission.getUserUid())
                            .orElse(null);

                    if (user == null) {
                        return null;
                    }

                    return SubmissionResponse.from(
                            submission,
                            user.getFirstName(),
                            user.getLastName()
                    );
                })
                .filter(response -> response != null)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Optional<SubmissionDetailResponse> getSubmission(Long submissionId, String instructorUid) {
        log.debug("Fetching submission {} for instructor {}", submissionId, instructorUid);

        return submissionRepository.findBySubmissionIdAndInstructorUid(submissionId, instructorUid)
                .flatMap(submission -> {

                    Optional<User> userOpt = userRepository.findByUid(submission.getUserUid());
                    if (userOpt.isEmpty()) {
                        return Optional.empty();
                    }

                    Optional<Assignment> assignmentOpt = assignmentRepository
                            .findById(submission.getAssignmentId());
                    if (assignmentOpt.isEmpty()) {
                        return Optional.empty();
                    }

                    User user = userOpt.get();
                    Assignment assignment = assignmentOpt.get();

                    return Optional.of(SubmissionDetailResponse.from(
                            submission,
                            assignment.getName(),
                            user.getFirstName(),
                            user.getLastName()
                    ));
                });
    }

    @Transactional
    public Optional<SubmissionResponse> gradeSubmission(Long submissionId, String instructorUid, GradeSubmissionRequest request) {
        log.info("Instructor {} grading submission {}", instructorUid, submissionId);

        return submissionRepository.findBySubmissionIdAndInstructorUid(submissionId, instructorUid)
                .flatMap(submission -> {
                    submission.setMarks(request.getMarks());

                    if (request.getValidationResponse() != null) {
                        submission.setValidationResponse(request.getValidationResponse());
                    }

                    Submission graded = submissionRepository.save(submission);
                    log.info("Submission {} graded with {} marks", submissionId, request.getMarks());

                    User user = userRepository.findByUid(graded.getUserUid())
                            .orElse(null);

                    if (user == null) {
                        return Optional.empty();
                    }

                    return Optional.of(SubmissionResponse.from(
                            graded,
                            user.getFirstName(),
                            user.getLastName()
                    ));
                });
    }

    @Transactional(readOnly = true)
    public Optional<SubmissionStatsResponse> getSubmissionStats(Long assignmentId, String instructorUid) {
        Optional<Assignment> assignment = assignmentRepository
                .findByAssignmentIdAndInstructorUid(assignmentId, instructorUid);

        if (assignment.isEmpty()) {
            return Optional.empty();
        }

        List<Submission> submissions = submissionRepository.findByAssignmentId(assignmentId);

        long totalSubmissions = submissions.size();
        long gradedSubmissions = submissions.stream()
                .filter(s -> s.getMarks() != null)
                .count();

        Double averageMarks = submissions.stream()
                .filter(s -> s.getMarks() != null)
                .mapToInt(Submission::getMarks)
                .average()
                .orElse(0.0);

        return Optional.of(SubmissionStatsResponse.builder()
                .assignmentId(assignmentId)
                .totalSubmissions((int) totalSubmissions)
                .gradedSubmissions((int) gradedSubmissions)
                .ungradedSubmissions((int) (totalSubmissions - gradedSubmissions))
                .averageMarks(averageMarks)
                .build());
    }
}
