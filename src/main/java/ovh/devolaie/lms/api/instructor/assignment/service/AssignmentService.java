package ovh.devolaie.lms.api.instructor.assignment.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ovh.devolaie.lms.database.dto.request.CreateAssignmentRequest;
import ovh.devolaie.lms.database.dto.request.UpdateAssignmentRequest;
import ovh.devolaie.lms.database.dto.response.AssignmentResponse;
import ovh.devolaie.lms.database.entity.Assignment;
import ovh.devolaie.lms.database.repository.AssignmentRepository;
import ovh.devolaie.lms.database.repository.CourseRepository;
import ovh.devolaie.lms.database.repository.SubmissionRepository;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Profile("!repoTest & (assignmentTest | default)")
@Slf4j
public class AssignmentService {
    private final AssignmentRepository assignmentRepository;
    private final CourseRepository courseRepository;
    private final SubmissionRepository submissionRepository;

    @Transactional(readOnly = true)
    public List<AssignmentResponse> getAssignmentsForCourse(Long courseId, String instructorUid) {
        log.info("Fetching assignments for course {} by instructor {}", courseId, instructorUid);

        if (!courseRepository.existsByCourseIdAndInstructorUid(courseId, instructorUid)) {
            return List.of();
        }

        return assignmentRepository.findByCourseIdOrderByOrderNum(courseId)
                .stream()
                .map(AssignmentResponse::from)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Optional<AssignmentResponse> getAssignment(Long assignmentId, String instructorUid) {
        log.info("Fetching assignment {} for instructor {}", assignmentId, instructorUid);

        return assignmentRepository.findByAssignmentIdAndInstructorUid(assignmentId, instructorUid)
                .map(AssignmentResponse::from);
    }

    @Transactional
    public Optional<AssignmentResponse> createAssignment(Long courseId, String instructorUid, CreateAssignmentRequest request) {
        log.info("Creating assignment '{}' for course {} by instructor {}",
                request.getName(), courseId, instructorUid);

        if (!courseRepository.existsByCourseIdAndInstructorUid(courseId, instructorUid)) {
            log.warn("Instructor {} does not own course {}", instructorUid, courseId);
            return Optional.empty();
        }

        Assignment assignment = Assignment.builder()
                .courseId(courseId)
                .name(request.getName())
                .description(request.getDescription())
                .inputData(request.getInputData())
                .outputData(request.getOutputData())
                .sim(request.getSim())
                .orderNum(request.getOrderNum())
                .build();

        Assignment saved = assignmentRepository.save(assignment);
        log.info("Assignment created with ID: {}", saved.getAssignmentId());

        return Optional.of(AssignmentResponse.from(saved));
    }

    @Transactional
    public Optional<AssignmentResponse> updateAssignment(Long assignmentId, String instructorUid, UpdateAssignmentRequest request) {
        log.info("Updating assignment {} by instructor {}", assignmentId, instructorUid);

        return assignmentRepository.findByAssignmentIdAndInstructorUid(assignmentId, instructorUid)
                .map(assignment -> {
                    assignment.setName(request.getName());
                    assignment.setDescription(request.getDescription());
                    assignment.setInputData(request.getInputData());
                    assignment.setOutputData(request.getOutputData());
                    assignment.setSim(request.getSim());
                    assignment.setOrderNum(request.getOrderNum());

                    Assignment updated = assignmentRepository.save(assignment);
                    log.info("Assignment {} updated successfully", assignmentId);

                    return AssignmentResponse.from(updated);
                });
    }

    @Transactional
    public boolean deleteAssignment(Long assignmentId, String instructorUid) {
        log.info("Deleting assignment {} by instructor {}", assignmentId, instructorUid);

        return assignmentRepository.findByAssignmentIdAndInstructorUid(assignmentId, instructorUid)
                .map(assignment -> {
                    assignmentRepository.delete(assignment);
                    log.info("Assignment {} deleted successfully", assignmentId);
                    return true;
                })
                .orElse(false);
    }
}
