package ovh.devolaie.lms.api.student.assignment.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ovh.devolaie.lms.api.student.assignment.service.StudentAssignmentService;
import ovh.devolaie.lms.database.dto.response.StudentAssignmentResponse;

import java.util.List;
import java.util.Map;

@Profile("!repoTest & (studentAssignmentTest | default)")
@RequestMapping("/api/v1/student/courses/{courseId}/assignments")
@RestController
@RequiredArgsConstructor
@Slf4j
public class StudentAssignmentController {
    private final StudentAssignmentService studentAssignmentService;

    @GetMapping
    public ResponseEntity<List<StudentAssignmentResponse>> getCourseAssignments(@PathVariable Long courseId, @AuthenticationPrincipal String studentUid) {
        log.debug("Student {} fetching assignments for course {}", studentUid, courseId);

        List<StudentAssignmentResponse> assignments = studentAssignmentService
                .getCourseAssignments(courseId, studentUid);

        return ResponseEntity.ok(assignments);
    }

    @GetMapping("/{assignmentId}")
    public ResponseEntity<?> getAssignmentDetails(@PathVariable Long courseId, @PathVariable Long assignmentId, @AuthenticationPrincipal String studentUid) {
        log.debug("Student {} fetching assignment {}", studentUid, assignmentId);

        return studentAssignmentService.getAssignmentDetails(assignmentId, studentUid)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() ->
                        ResponseEntity.status(HttpStatus.NOT_FOUND)
                                .body(Map.of(
                                        "error",
                                        "Assignment not found or you don't have access"
                                ))
                );
    }
}
