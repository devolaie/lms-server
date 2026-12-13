package ovh.devolaie.lms.api.instructor.submission.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import ovh.devolaie.lms.api.instructor.submission.service.SubmissionService;
import ovh.devolaie.lms.database.dto.request.GradeSubmissionRequest;
import ovh.devolaie.lms.database.dto.response.SubmissionResponse;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/instructor/courses/{courseId}/assignments/{assignmentId}/submissions")
@Profile("!repoTest & (submissionTest | default)")
@RequiredArgsConstructor
@Slf4j
public class SubmissionController {
    private final SubmissionService submissionService;

    @GetMapping
    public ResponseEntity<List<SubmissionResponse>> getAllSubmissions(@PathVariable Long courseId, @PathVariable Long assignmentId, @AuthenticationPrincipal String instructorUid) {
        List<SubmissionResponse> submissions =
                submissionService.getSubmissionsForAssignment(assignmentId, instructorUid);
        return ResponseEntity.ok(submissions);
    }

    @GetMapping("/{submissionId}")
    public ResponseEntity<?> getSubmission(@PathVariable Long courseId, @PathVariable Long assignmentId, @PathVariable Long submissionId, @AuthenticationPrincipal String instructorUid) {
        return submissionService.getSubmission(submissionId, instructorUid)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{submissionId}/grade")
    public ResponseEntity<?> gradeSubmission(@PathVariable Long courseId, @PathVariable Long assignmentId, @PathVariable Long submissionId, @AuthenticationPrincipal String instructorUid, @Valid @RequestBody GradeSubmissionRequest request) {
        log.info("Instructor {} grading submission {}", instructorUid, submissionId);

        return submissionService.gradeSubmission(submissionId, instructorUid, request)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() ->
                        ResponseEntity.status(HttpStatus.NOT_FOUND)
                                .body(Map.of(
                                        "error", "Submission not found or you don't have access"
                                ))
                );
    }

    @GetMapping("/stats")
    public ResponseEntity<?> getSubmissionStats(@PathVariable Long courseId, @PathVariable Long assignmentId, @AuthenticationPrincipal String instructorUid) {
        return submissionService.getSubmissionStats(assignmentId, instructorUid)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}
