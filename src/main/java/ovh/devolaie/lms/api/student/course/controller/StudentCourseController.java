package ovh.devolaie.lms.api.student.course.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import ovh.devolaie.lms.api.student.course.service.StudentCourseService;
import ovh.devolaie.lms.database.dto.request.CourseSearchRequest;
import ovh.devolaie.lms.database.dto.request.EnrollCourseRequest;
import ovh.devolaie.lms.database.dto.response.PageResponse;
import ovh.devolaie.lms.database.dto.response.StudentCourseResponse;

import java.util.List;
import java.util.Map;

@Profile("!repoTest & (studentCourseTest | default)")
@RestController
@RequestMapping("/api/v1/student/courses")
@RequiredArgsConstructor
@Slf4j
public class StudentCourseController {
    private final StudentCourseService studentCourseService;

    @GetMapping
    public ResponseEntity<PageResponse<StudentCourseResponse>> getAllCourses(
            @AuthenticationPrincipal String studentUid,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "name") String sort
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(sort));
        Page<StudentCourseResponse> coursePage = studentCourseService.getAllCourses(studentUid, pageable);

        PageResponse<StudentCourseResponse> response = PageResponse.<StudentCourseResponse>builder()
                .content(coursePage.getContent())
                .pageNumber(coursePage.getNumber())
                .pageSize(coursePage.getSize())
                .totalElements(coursePage.getTotalElements())
                .totalPages(coursePage.getTotalPages())
                .first(coursePage.isFirst())
                .last(coursePage.isLast())
                .build();

        return ResponseEntity.ok(response);
    }

    @GetMapping("/search")
    public ResponseEntity<PageResponse<StudentCourseResponse>> searchCourses(
            @AuthenticationPrincipal String studentUid,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String instructorName,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "name") String sort
    ) {
        CourseSearchRequest searchRequest = CourseSearchRequest.builder()
                .name(name)
                .instructorName(instructorName)
                .build();

        Pageable pageable = PageRequest.of(page, size, Sort.by(sort));
        Page<StudentCourseResponse> coursePage = studentCourseService.searchCourses(
                studentUid, searchRequest, pageable);

        PageResponse<StudentCourseResponse> response = PageResponse.<StudentCourseResponse>builder()
                .content(coursePage.getContent())
                .pageNumber(coursePage.getNumber())
                .pageSize(coursePage.getSize())
                .totalElements(coursePage.getTotalElements())
                .totalPages(coursePage.getTotalPages())
                .first(coursePage.isFirst())
                .last(coursePage.isLast())
                .build();

        return ResponseEntity.ok(response);
    }

    @GetMapping("/enrolled")
    public ResponseEntity<List<StudentCourseResponse>> getEnrolledCourses(@AuthenticationPrincipal String studentUid) {
        List<StudentCourseResponse> courses = studentCourseService.getEnrolledCourses(studentUid);
        return ResponseEntity.ok(courses);
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getCourseDetails(@PathVariable Long id, @AuthenticationPrincipal String studentUid) {
        return studentCourseService.getCourseDetails(id, studentUid)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() ->
                        ResponseEntity.status(HttpStatus.NOT_FOUND)
                                .body(Map.of(
                                        "error", "Course not found"
                                ))
                );
    }

    @PostMapping("/enroll")
    public ResponseEntity<?> enrollInCourse(@AuthenticationPrincipal String studentUid, @Valid @RequestBody EnrollCourseRequest request) {
        log.info("Student {} enrolling in course {}", studentUid, request.getCourseId());

        return studentCourseService.enrollInCourse(studentUid, request)
                .<ResponseEntity<?>>map(response ->
                        ResponseEntity.status(HttpStatus.CREATED).body(response)
                )
                .orElseGet(() ->
                        ResponseEntity.status(HttpStatus.BAD_REQUEST)
                                .body(Map.of(
                                        "error",
                                        "Failed to enroll. Check passcode or enrollment status."
                                ))
                );
    }

    @DeleteMapping("/{id}/leave")
    public ResponseEntity<?> leaveCourse(@PathVariable Long id, @AuthenticationPrincipal String studentUid) {
        log.info("Student {} leaving course {}", studentUid, id);

        boolean success = studentCourseService.leaveCourse(id, studentUid);

        if (success) {
            return ResponseEntity.ok(Map.of("message", "Successfully left course"));
        } else {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Not enrolled in this course"));
        }
    }
}
