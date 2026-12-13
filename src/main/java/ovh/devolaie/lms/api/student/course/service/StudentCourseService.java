package ovh.devolaie.lms.api.student.course.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ovh.devolaie.lms.database.data.EnrollmentId;
import ovh.devolaie.lms.database.dto.request.CourseSearchRequest;
import ovh.devolaie.lms.database.dto.request.EnrollCourseRequest;
import ovh.devolaie.lms.database.dto.response.EnrollmentResponse;
import ovh.devolaie.lms.database.dto.response.StudentCourseDetailResponse;
import ovh.devolaie.lms.database.dto.response.StudentCourseResponse;
import ovh.devolaie.lms.database.entity.Assignment;
import ovh.devolaie.lms.database.entity.Course;
import ovh.devolaie.lms.database.entity.Enrollment;
import ovh.devolaie.lms.database.repository.*;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Profile("!repoTest & (studentCourseTest | default)")
@Service
@Slf4j
@RequiredArgsConstructor
public class StudentCourseService {
    private final CourseRepository courseRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final UserRepository userRepository;
    private final AssignmentRepository assignmentRepository;
    private final SubmissionRepository submissionRepository;

    @Transactional(readOnly = true)
    public Page<StudentCourseResponse> getAllCourses(String studentUid, Pageable pageable) {
        log.debug("Fetching courses for student: {} (page {})", studentUid, pageable.getPageNumber());

        Page<Course> coursePage = courseRepository.findAll(pageable);

        return coursePage.map(course -> buildCourseResponse(course, studentUid));
    }

    @Transactional(readOnly = true)
    public Page<StudentCourseResponse> searchCourses(String studentUid, CourseSearchRequest searchRequest, Pageable pageable) {
        log.debug("Searching courses with criteria: {}", searchRequest);

        Page<Course> coursePage;

        if (searchRequest.getName() != null && !searchRequest.getName().isBlank()) {
            coursePage = courseRepository.findByNameContainingIgnoreCase(
                    searchRequest.getName(), pageable);
        } else if (searchRequest.getInstructorName() != null &&
                !searchRequest.getInstructorName().isBlank()) {
            coursePage = courseRepository.findByInstructorNameContaining(
                    searchRequest.getInstructorName(), pageable);
        } else {
            coursePage = courseRepository.findAll(pageable);
        }

        return coursePage.map(course -> buildCourseResponse(course, studentUid));
    }

    @Transactional(readOnly = true)
    public Optional<StudentCourseDetailResponse> getCourseDetails(Long courseId, String studentUid) {
        log.debug("Fetching course details {} for student {}", courseId, studentUid);

        return courseRepository.findById(courseId)
                .map(course -> {
                    boolean isEnrolled = enrollmentRepository.existsByCourseIdAndUserUid(
                            courseId, studentUid);

                    String instructorName = userRepository.findByUid(course.getInstructorUid())
                            .map(user -> user.getFirstName() + " " + user.getLastName())
                            .orElse("Unknown");

                    int enrolledCount = enrollmentRepository.countByCourseId(courseId);
                    int assignmentsCount = assignmentRepository.countByCourseId(courseId);

                    int completedAssignments = 0;
                    if (isEnrolled) {
                        List<Long> assignmentIds = assignmentRepository.findByCourseId(courseId)
                                .stream()
                                .map(Assignment::getAssignmentId)
                                .collect(Collectors.toList());

                        completedAssignments = (int) assignmentIds.stream()
                                .filter(assignmentId -> submissionRepository
                                        .existsByAssignmentIdAndUserUid(assignmentId, studentUid))
                                .count();
                    }

                    return StudentCourseDetailResponse.from(
                            course,
                            instructorName,
                            enrolledCount,
                            assignmentsCount,
                            completedAssignments,
                            isEnrolled
                    );
                });
    }

    @Transactional
    public Optional<EnrollmentResponse> enrollInCourse(String studentUid, EnrollCourseRequest request) {
        log.info("Student {} attempting to enroll in course {}", studentUid, request.getCourseId());

        return courseRepository.findById(request.getCourseId())
                .flatMap(course -> {
                    if (enrollmentRepository.existsByCourseIdAndUserUid(
                            course.getCourseId(), studentUid)) {
                        log.warn("Student {} already enrolled in course {}",
                                studentUid, course.getCourseId());
                        return Optional.empty();
                    }

                    if (!isPasscodeValid(course, request.getPasscode())) {
                        log.warn("Invalid passcode for course {}", course.getCourseId());
                        return Optional.empty();
                    }

                    Enrollment enrollment = Enrollment.builder()
                            .courseId(course.getCourseId())
                            .userUid(studentUid)
                            .build();

                    enrollmentRepository.save(enrollment);
                    log.info("Student {} successfully enrolled in course {}",
                            studentUid, course.getCourseId());

                    return Optional.of(EnrollmentResponse.success(course));
                });
    }

    @Transactional
    public boolean leaveCourse(Long courseId, String studentUid) {
        log.info("Student {} leaving course {}", studentUid, courseId);

        if (!enrollmentRepository.existsByCourseIdAndUserUid(courseId, studentUid)) {
            log.warn("Student {} not enrolled in course {}", studentUid, courseId);
            return false;
        }

        EnrollmentId enrollmentId = new EnrollmentId(courseId, studentUid);
        enrollmentRepository.deleteById(enrollmentId);

        log.info("Student {} successfully left course {}", studentUid, courseId);
        return true;
    }

    @Transactional(readOnly = true)
    public List<StudentCourseResponse> getEnrolledCourses(String studentUid) {
        log.debug("Fetching enrolled courses for student {}", studentUid);

        List<Long> enrolledCourseIds = enrollmentRepository.findByUserUid(studentUid)
                .stream()
                .map(Enrollment::getCourseId)
                .collect(Collectors.toList());

        return enrolledCourseIds.stream()
                .map(courseId -> courseRepository.findById(courseId).orElse(null))
                .filter(course -> course != null)
                .map(course -> buildCourseResponse(course, studentUid))
                .collect(Collectors.toList());
    }

    private StudentCourseResponse buildCourseResponse(Course course, String studentUid) {
        String instructorName = userRepository.findByUid(course.getInstructorUid())
                .map(user -> user.getFirstName() + " " + user.getLastName())
                .orElse("Unknown");

        int enrolledCount = enrollmentRepository.countByCourseId(course.getCourseId());
        boolean isEnrolled = enrollmentRepository.existsByCourseIdAndUserUid(
                course.getCourseId(), studentUid);

        return StudentCourseResponse.from(course, instructorName, enrolledCount, isEnrolled);
    }

    private boolean isPasscodeValid(Course course, String providedPasscode) {
        if (course.getPasscode() == null || course.getPasscode().isBlank()) {
            return true;
        }

        return course.getPasscode().equals(providedPasscode);
    }
}
