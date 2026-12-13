package ovh.devolaie.lms.api.instructor.course.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ovh.devolaie.lms.database.data.EnrollmentId;
import ovh.devolaie.lms.database.dto.request.CreateCourseRequest;
import ovh.devolaie.lms.database.dto.request.UpdateCourseRequest;
import ovh.devolaie.lms.database.dto.response.CourseDetailResponse;
import ovh.devolaie.lms.database.dto.response.CourseResponse;
import ovh.devolaie.lms.database.dto.response.EnrolledUserResponse;
import ovh.devolaie.lms.database.entity.Course;
import ovh.devolaie.lms.database.entity.Enrollment;
import ovh.devolaie.lms.database.repository.CourseRepository;
import ovh.devolaie.lms.database.repository.EnrollmentRepository;
import ovh.devolaie.lms.database.repository.UserRepository;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Profile("!repoTest & (courseTest | default)")
@Slf4j
public class CourseService {
    private final CourseRepository courseRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final UserRepository userRepository;

    @Transactional
    public CourseResponse createCourse(CreateCourseRequest request, String instructorUid) {
        log.info("Creating course '{}' for instructor: {}", request.getName(), instructorUid);

        Course course = Course.builder()
                .instructorUid(instructorUid)
                .name(request.getName())
                .description(request.getDescription())
                .passcode(request.getPasscode())
                .build();

        Course saved = courseRepository.save(course);

        log.info("Course created successfully with ID: {}", saved.getCourseId());

        return CourseResponse.builder()
                .courseId(saved.getCourseId())
                .name(saved.getName())
                .description(saved.getDescription())
                .passcode(saved.getPasscode())
                .build();
    }

    @Transactional(readOnly = true)
    public List<CourseResponse> getInstructorCourses(String instructorUid) {
        log.debug("Fetching courses for instructor: {}", instructorUid);

        return courseRepository.findByInstructorUid(instructorUid)
                .stream()
                .map(course -> CourseResponse.builder()
                        .courseId(course.getCourseId())
                        .name(course.getName())
                        .description(course.getDescription())
                        .passcode(course.getPasscode())
                        .build())
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Optional<CourseDetailResponse> getCourse(
            Long courseId, String instructorUid
    ) {
        log.debug("Fetching course {} for instructor {}",
                courseId,
                instructorUid
        );

        return courseRepository
                .findByCourseIdAndInstructorUid(
                        courseId, instructorUid)
                .map(course -> {
                    int enrolledCount = enrollmentRepository
                            .countByCourseId(courseId);
                    return CourseDetailResponse
                            .from(course, enrolledCount);
                });
    }

    @Transactional
    public Optional<CourseResponse> updateCourse(Long courseId, UpdateCourseRequest request, String instructorUid) {
        log.info("Updating course {} for instructor {}", courseId, instructorUid);

        return courseRepository.findByCourseIdAndInstructorUid(courseId, instructorUid)
                .map(course -> {
                    course.setName(request.getName());
                    course.setDescription(request.getDescription());
                    course.setPasscode(request.getPasscode());

                    Course updated = courseRepository.save(course);

                    log.info("Course {} updated successfully", courseId);

                    return CourseResponse.builder()
                            .courseId(updated.getCourseId())
                            .name(updated.getName())
                            .description(updated.getDescription())
                            .passcode(updated.getPasscode())
                            .build();
                });
    }

    @Transactional
    public boolean deleteCourse(Long courseId, String instructorUid) {
        log.info("Deleting course {} for instructor {}", courseId, instructorUid);

        if (!courseRepository.existsByCourseIdAndInstructorUid(courseId, instructorUid)) {
            return false;
        }

        enrollmentRepository.deleteByCourseId(courseId);

        courseRepository.deleteById(courseId);

        log.info("Course {} deleted successfully", courseId);
        return true;
    }

    @Transactional(readOnly = true)
    public List<EnrolledUserResponse> getEnrolledUsers(Long courseId, String instructorUid) {
        log.debug("Fetching enrolled users for course {}", courseId);

        if (!courseRepository.existsByCourseIdAndInstructorUid(courseId, instructorUid)) {
            return List.of();
        }

        List<String> enrolledUserUids = enrollmentRepository.findByCourseId(courseId)
                .stream()
                .map(Enrollment::getUserUid)
                .collect(Collectors.toList());

        return enrolledUserUids.stream()
                .map(uid -> userRepository.findByUid(uid)
                        .map(user -> EnrolledUserResponse.builder()
                                .userUid(user.getUid())
                                .firstName(user.getFirstName())
                                .lastName(user.getLastName())
                                .build())
                        .orElse(null))
                .filter(response -> response != null)
                .collect(Collectors.toList());
    }

    @Transactional
    public boolean kickStudent(Long courseId, String userUid, String instructorUid) {
        log.info("Kicking student {} from course {} by instructor {}", userUid, courseId, instructorUid);

        if (!courseRepository.existsByCourseIdAndInstructorUid(courseId, instructorUid)) {
            log.warn("Course {} not found or instructor {} doesn't have access", courseId, instructorUid);
            return false;
        }

        if (!enrollmentRepository.existsByCourseIdAndUserUid(courseId, userUid)) {
            log.warn("Student {} not enrolled in course {}", userUid, courseId);
            return false;
        }

        EnrollmentId enrollmentId = EnrollmentId.builder()
                .courseId(courseId)
                .userUid(userUid)
                .build();

        enrollmentRepository.deleteById(enrollmentId);

        log.info("Student {} successfully removed from course {}", userUid, courseId);
        return true;
    }
}
