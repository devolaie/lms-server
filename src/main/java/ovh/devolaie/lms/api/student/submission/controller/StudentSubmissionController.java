package ovh.devolaie.lms.api.student.submission.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import ovh.devolaie.lms.api.student.submission.service.StudentSubmissionService;
import ovh.devolaie.lms.database.dto.request.CreateSubmissionRequest;
import ovh.devolaie.lms.database.dto.request.UpdateSubmissionRequest;

import java.util.Map;

@Profile("!repoTest & (studentSubmissionTest | default)")
@RestController
@RequestMapping("/api/v1/student/submissions")
@RequiredArgsConstructor
@Slf4j
public class StudentSubmissionController {
    private final StudentSubmissionService studentSubmissionService;

    @PostMapping
    public ResponseEntity<?> submitAssignment(@AuthenticationPrincipal String studentUid, @Valid @RequestBody CreateSubmissionRequest request) {
        log.info("Student {} submitting assignment {}", studentUid, request.getAssignmentId());

        return studentSubmissionService.submitAssignment(studentUid, request)
                .<ResponseEntity<?>>map(response ->
                        ResponseEntity.status(HttpStatus.CREATED).body(response)
                )
                .orElseGet(() ->
                        ResponseEntity.status(HttpStatus.BAD_REQUEST)
                                .body(Map.of(
                                        "error",
                                        "Failed to submit. Check enrollment status or if submission already exists."
                                ))
                );
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateSubmission(@PathVariable Long id, @AuthenticationPrincipal String studentUid, @Valid @RequestBody UpdateSubmissionRequest request) {
        log.info("Student {} updating submission {}", studentUid, id);

        return studentSubmissionService.updateSubmission(id, studentUid, request)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() ->
                        ResponseEntity.status(HttpStatus.NOT_FOUND)
                                .body(Map.of(
                                        "error",
                                        "Submission not found or you don't have access"
                                ))
                );
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteSubmission(@PathVariable Long id, @AuthenticationPrincipal String studentUid) {
        log.info("Student {} deleting submission {}", studentUid, id);

        return studentSubmissionService.deleteSubmission(id, studentUid)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() ->
                        ResponseEntity.status(HttpStatus.NOT_FOUND)
                                .body(Map.of(
                                        "error",
                                        "Submission not found or you don't have access"
                                ))
                );
    }

    @GetMapping("/assignment/{assignmentId}")
    public ResponseEntity<?> getMySubmission(@PathVariable Long assignmentId, @AuthenticationPrincipal String studentUid) {
        log.debug("Student {} fetching submission for assignment {}", studentUid, assignmentId);

        return studentSubmissionService.getMySubmission(assignmentId, studentUid)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() ->
                        ResponseEntity.status(HttpStatus.NOT_FOUND)
                                .body(Map.of(
                                        "error",
                                        "No submission found"
                                ))
                );
    }
}
