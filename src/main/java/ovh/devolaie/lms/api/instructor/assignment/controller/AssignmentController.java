package ovh.devolaie.lms.api.instructor.assignment.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import ovh.devolaie.lms.api.instructor.assignment.service.AssignmentService;
import ovh.devolaie.lms.database.dto.request.CreateAssignmentRequest;
import ovh.devolaie.lms.database.dto.request.UpdateAssignmentRequest;
import ovh.devolaie.lms.database.dto.response.AssignmentResponse;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/instructor/courses/{courseId}/assignments")
@RequiredArgsConstructor
@Profile("!repoTest & (assignmentTest | default)")
@Slf4j
public class AssignmentController {
    private final AssignmentService assignmentService;

    @GetMapping
    public ResponseEntity<List<AssignmentResponse>> getAllAssignments(@PathVariable Long courseId, @AuthenticationPrincipal String instructorUid) {
        List<AssignmentResponse> assignments =
                assignmentService.getAssignmentsForCourse(courseId, instructorUid);
        return ResponseEntity.ok(assignments);
    }

    @GetMapping("/{assignmentId}")
    public ResponseEntity<?> getAssignment(@PathVariable Long courseId, @PathVariable Long assignmentId, @AuthenticationPrincipal String instructorUid) {
        return assignmentService.getAssignment(assignmentId, instructorUid)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() ->
                        ResponseEntity.status(HttpStatus.NOT_FOUND)
                                .body(Map.of(
                                        "error", "Assignment not found or you don't have access"
                                ))
                );
    }

    @PostMapping
    public ResponseEntity<?> createAssignment(@PathVariable Long courseId, @AuthenticationPrincipal String instructorUid, @Valid @RequestBody CreateAssignmentRequest request) {
        log.info("Instructor {} creating assignment for course {}", instructorUid, courseId);

        return assignmentService.createAssignment(courseId, instructorUid, request)
                .<ResponseEntity<?>>map(response ->
                        ResponseEntity.status(HttpStatus.CREATED).body(response)
                )
                .orElseGet(() ->
                        ResponseEntity.status(HttpStatus.NOT_FOUND)
                                .body(Map.of(
                                        "error", "Course not found or you don't have access"
                                ))
                );
    }

    @PutMapping("/{assignmentId}")
    public ResponseEntity<?> updateAssignment(@PathVariable Long courseId, @PathVariable Long assignmentId, @AuthenticationPrincipal String instructorUid, @Valid @RequestBody UpdateAssignmentRequest request) {
        log.info("Instructor {} updating assignment {}", instructorUid, assignmentId);

        return assignmentService.updateAssignment(assignmentId, instructorUid, request)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() ->
                        ResponseEntity.status(HttpStatus.NOT_FOUND)
                                .body(Map.of(
                                        "error", "Assignment not found or you don't have access"
                                ))
                );
    }

    @DeleteMapping("/{assignmentId}")
    public ResponseEntity<?> deleteAssignment(@PathVariable Long courseId, @PathVariable Long assignmentId, @AuthenticationPrincipal String instructorUid) {
        log.info("Instructor {} deleting assignment {}", instructorUid, assignmentId);

        boolean deleted = assignmentService.deleteAssignment(assignmentId, instructorUid);

        if (deleted) {
            return ResponseEntity.ok(Map.of("message", "Assignment deleted successfully"));
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Assignment not found or you don't have access"));
        }
    }
}
