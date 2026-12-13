package ovh.devolaie.lms.api.instructor.course.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import ovh.devolaie.lms.api.instructor.course.service.CourseService;
import ovh.devolaie.lms.database.dto.request.CreateCourseRequest;
import ovh.devolaie.lms.database.dto.request.UpdateCourseRequest;
import ovh.devolaie.lms.database.dto.response.CourseResponse;
import ovh.devolaie.lms.database.dto.response.EnrolledUserResponse;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/instructor/courses")
@Profile("!repoTest & (courseTest | default)")
@RequiredArgsConstructor
@Slf4j
public class CourseController {
    private final CourseService courseService;

    @PostMapping
    public ResponseEntity<?> createCourse(
            @Valid @RequestBody CreateCourseRequest request,
            @AuthenticationPrincipal String instructorUid
    ) {
        try {
            log.info("Instructor {} creating course", instructorUid);
            CourseResponse response = courseService
                    .createCourse(request, instructorUid);
            return ResponseEntity
                    .status(HttpStatus.CREATED)
                    .body(response);
        } catch (Exception e) {
            log.error("Error creating course", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to create course"));
        }
    }

    @GetMapping
    public ResponseEntity<List<CourseResponse>> getInstructorCourses(@AuthenticationPrincipal String instructorUid) {
        List<CourseResponse> courses = courseService.getInstructorCourses(instructorUid);
        return ResponseEntity.ok(courses);
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getCourse(@PathVariable Long id, @AuthenticationPrincipal String instructorUid) {
        return courseService.getCourse(id, instructorUid)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() ->
                        ResponseEntity.status(HttpStatus.NOT_FOUND)
                                .body(Map.of(
                                        "error", "Course not found or you don't have access"
                                ))
                );
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateCourse(@PathVariable Long id, @Valid @RequestBody UpdateCourseRequest request, @AuthenticationPrincipal String instructorUid) {
        log.info("Instructor {} updating course {}", instructorUid, id);

        return courseService.updateCourse(id, request, instructorUid)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() ->
                        ResponseEntity.status(HttpStatus.NOT_FOUND)
                                .body(Map.of(
                                        "error", "Course not found or you don't have access"
                                ))
                );
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteCourse(@PathVariable Long id, @AuthenticationPrincipal String instructorUid) {
        log.info("Instructor {} deleting course {}", instructorUid, id);

        boolean deleted = courseService.deleteCourse(id, instructorUid);

        if (deleted) {
            return ResponseEntity.ok(Map.of("message", "Course deleted successfully"));
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Course not found or you don't have access"));
        }
    }

    @GetMapping("/{id}/users")
    public ResponseEntity<List<EnrolledUserResponse>> getEnrolledUsers(@PathVariable Long id, @AuthenticationPrincipal String instructorUid) {
        List<EnrolledUserResponse> users = courseService.getEnrolledUsers(id, instructorUid);
        return ResponseEntity.ok(users);
    }

    @DeleteMapping("/{id}/users/{userUid}")
    public ResponseEntity<?> kickStudent(
            @PathVariable Long id,
            @PathVariable String userUid,
            @AuthenticationPrincipal String instructorUid) {

        log.info("Instructor {} kicking student {} from course {}", instructorUid, userUid, id);

        boolean removed = courseService.kickStudent(id, userUid, instructorUid);

        if (removed) {
            return ResponseEntity.ok(Map.of(
                    "message", "Student removed from course successfully",
                    "courseId", id,
                    "userUid", userUid
            ));
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Course not found, you don't have access, or student not enrolled"));
        }
    }
}
