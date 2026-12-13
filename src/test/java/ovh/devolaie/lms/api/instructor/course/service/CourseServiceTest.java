package ovh.devolaie.lms.api.instructor.course.service;

import com.google.firebase.auth.FirebaseAuth;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ovh.devolaie.lms.database.dto.request.CreateCourseRequest;
import ovh.devolaie.lms.database.dto.request.UpdateCourseRequest;
import ovh.devolaie.lms.database.dto.response.CourseDetailResponse;
import ovh.devolaie.lms.database.dto.response.CourseResponse;
import ovh.devolaie.lms.database.dto.response.EnrolledUserResponse;
import ovh.devolaie.lms.database.entity.Course;
import ovh.devolaie.lms.database.entity.Enrollment;
import ovh.devolaie.lms.database.entity.User;
import ovh.devolaie.lms.database.repository.CourseRepository;
import ovh.devolaie.lms.database.repository.EnrollmentRepository;
import ovh.devolaie.lms.database.repository.UserRepository;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class CourseServiceTest {
    @Mock
    private FirebaseAuth firebaseAuth;

    @Mock
    private CourseRepository courseRepository;

    @Mock
    private EnrollmentRepository enrollmentRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private CourseService courseService;

    private Course mockCourse;
    private static final String INSTRUCTOR_UID = "instructor-123";
    private static final Long COURSE_ID = 1L;

    @BeforeEach
    void setup() {
        mockCourse = Course.builder()
                .courseId(COURSE_ID)
                .instructorUid(INSTRUCTOR_UID)
                .name("Introduction to Java")
                .description("Learn Java basics")
                .passcode("JAVA101")
                .build();
    }

    @Test
    void createCourse_WithValidData_Success() {
        CreateCourseRequest request = CreateCourseRequest.builder()
                .name("Introduction to Java")
                .description("Learn Java basics")
                .passcode("JAVA101")
                .build();

        when(courseRepository.save(any(Course.class))).thenReturn(mockCourse);

        CourseResponse response = courseService.createCourse(request, INSTRUCTOR_UID);

        assertThat(response).isNotNull();
        assertThat(response.getCourseId()).isEqualTo(COURSE_ID);
        assertThat(response.getName()).isEqualTo("Introduction to Java");
        assertThat(response.getDescription()).isEqualTo("Learn Java basics");
        assertThat(response.getPasscode()).isEqualTo("JAVA101");

        verify(courseRepository).save(argThat(course ->
                course.getInstructorUid().equals(INSTRUCTOR_UID) &&
                        course.getName().equals("Introduction to Java")
        ));
    }

    @Test
    void createCourse_WithNullDescription_Success() {
        CreateCourseRequest request = CreateCourseRequest.builder()
                .name("Test Course")
                .description(null)
                .passcode("TEST")
                .build();

        Course courseWithNullDesc = Course.builder()
                .courseId(COURSE_ID)
                .instructorUid(INSTRUCTOR_UID)
                .name("Test Course")
                .description(null)
                .passcode("TEST")
                .build();

        when(courseRepository.save(any(Course.class))).thenReturn(courseWithNullDesc);

        CourseResponse response = courseService.createCourse(request, INSTRUCTOR_UID);

        assertThat(response.getDescription()).isNull();
    }

    @Test
    void getInstructorCourses_WithMultipleCourses_ReturnsAll() {
        Course course1 = Course.builder()
                .courseId(1L)
                .instructorUid(INSTRUCTOR_UID)
                .name("Java 101")
                .build();

        Course course2 = Course.builder()
                .courseId(2L)
                .instructorUid(INSTRUCTOR_UID)
                .name("Python 101")
                .build();

        when(courseRepository.findByInstructorUid(INSTRUCTOR_UID))
                .thenReturn(List.of(course1, course2));

        List<CourseResponse> courses = courseService.getInstructorCourses(INSTRUCTOR_UID);

        assertThat(courses).hasSize(2);
        assertThat(courses).extracting(CourseResponse::getName)
                .containsExactly("Java 101", "Python 101");

        verify(courseRepository).findByInstructorUid(INSTRUCTOR_UID);
    }

    @Test
    void getInstructorCourses_WithNoCourses_ReturnsEmptyList() {
        when(courseRepository.findByInstructorUid(INSTRUCTOR_UID))
                .thenReturn(List.of());

        List<CourseResponse> courses = courseService.getInstructorCourses(INSTRUCTOR_UID);

        assertThat(courses).isEmpty();
    }

    @Test
    void getCourse_WhenCourseExists_ReturnsWithEnrollmentCount() {
        when(courseRepository.findByCourseIdAndInstructorUid(COURSE_ID, INSTRUCTOR_UID))
                .thenReturn(Optional.of(mockCourse));
        when(enrollmentRepository.countByCourseId(COURSE_ID)).thenReturn(5);

        Optional<CourseDetailResponse> response = courseService.getCourse(COURSE_ID, INSTRUCTOR_UID);

        assertThat(response).isPresent();
        assertThat(response.get().getCourseId()).isEqualTo(COURSE_ID);
        assertThat(response.get().getName()).isEqualTo("Introduction to Java");
        assertThat(response.get().getEnrolledCount()).isEqualTo(5);

        verify(courseRepository).findByCourseIdAndInstructorUid(COURSE_ID, INSTRUCTOR_UID);
        verify(enrollmentRepository).countByCourseId(COURSE_ID);
    }

    @Test
    void getCourse_WhenCourseNotFound_ReturnsEmpty() {
        when(courseRepository.findByCourseIdAndInstructorUid(COURSE_ID, INSTRUCTOR_UID))
                .thenReturn(Optional.empty());

        Optional<CourseDetailResponse> response = courseService.getCourse(COURSE_ID, INSTRUCTOR_UID);

        assertThat(response).isEmpty();
        verify(enrollmentRepository, never()).countByCourseId(any());
    }

    @Test
    void getCourse_WhenWrongInstructor_ReturnsEmpty() {
        String wrongInstructor = "wrong-instructor";
        when(courseRepository.findByCourseIdAndInstructorUid(COURSE_ID, wrongInstructor))
                .thenReturn(Optional.empty());

        Optional<CourseDetailResponse> response = courseService.getCourse(COURSE_ID, wrongInstructor);

        assertThat(response).isEmpty();
    }

    @Test
    void updateCourse_WithValidData_Success() {
        UpdateCourseRequest request = UpdateCourseRequest.builder()
                .name("Updated Course Name")
                .description("Updated description")
                .passcode("NEW123")
                .build();

        when(courseRepository.findByCourseIdAndInstructorUid(COURSE_ID, INSTRUCTOR_UID))
                .thenReturn(Optional.of(mockCourse));
        when(courseRepository.save(any(Course.class))).thenReturn(mockCourse);

        Optional<CourseResponse> response = courseService.updateCourse(COURSE_ID, request, INSTRUCTOR_UID);

        assertThat(response).isPresent();
        assertThat(mockCourse.getName()).isEqualTo("Updated Course Name");
        assertThat(mockCourse.getDescription()).isEqualTo("Updated description");
        assertThat(mockCourse.getPasscode()).isEqualTo("NEW123");

        verify(courseRepository).save(mockCourse);
    }

    @Test
    void updateCourse_WhenCourseNotFound_ReturnsEmpty() {
        UpdateCourseRequest request = UpdateCourseRequest.builder()
                .name("Updated Name")
                .build();

        when(courseRepository.findByCourseIdAndInstructorUid(COURSE_ID, INSTRUCTOR_UID))
                .thenReturn(Optional.empty());

        Optional<CourseResponse> response = courseService.updateCourse(COURSE_ID, request, INSTRUCTOR_UID);

        assertThat(response).isEmpty();
        verify(courseRepository, never()).save(any());
    }

    @Test
    void updateCourse_WhenWrongInstructor_ReturnsEmpty() {
        UpdateCourseRequest request = UpdateCourseRequest.builder()
                .name("Updated Name")
                .build();

        String wrongInstructor = "wrong-instructor";
        when(courseRepository.findByCourseIdAndInstructorUid(COURSE_ID, wrongInstructor))
                .thenReturn(Optional.empty());

        Optional<CourseResponse> response = courseService.updateCourse(COURSE_ID, request, wrongInstructor);

        assertThat(response).isEmpty();
    }

    @Test
    void deleteCourse_WhenCourseExists_Success() {
        when(courseRepository.existsByCourseIdAndInstructorUid(COURSE_ID, INSTRUCTOR_UID))
                .thenReturn(true);

        boolean deleted = courseService.deleteCourse(COURSE_ID, INSTRUCTOR_UID);

        assertThat(deleted).isTrue();
        verify(enrollmentRepository).deleteByCourseId(COURSE_ID);
        verify(courseRepository).deleteById(COURSE_ID);
    }

    @Test
    void deleteCourse_WhenCourseNotFound_ReturnsFalse() {
        when(courseRepository.existsByCourseIdAndInstructorUid(COURSE_ID, INSTRUCTOR_UID))
                .thenReturn(false);

        boolean deleted = courseService.deleteCourse(COURSE_ID, INSTRUCTOR_UID);

        assertThat(deleted).isFalse();
        verify(enrollmentRepository, never()).deleteByCourseId(any());
        verify(courseRepository, never()).deleteById(any());
    }

    @Test
    void deleteCourse_WhenWrongInstructor_ReturnsFalse() {
        String wrongInstructor = "wrong-instructor";
        when(courseRepository.existsByCourseIdAndInstructorUid(COURSE_ID, wrongInstructor))
                .thenReturn(false);

        boolean deleted = courseService.deleteCourse(COURSE_ID, wrongInstructor);

        assertThat(deleted).isFalse();
    }

    @Test
    void getEnrolledUsers_WhenCourseExists_ReturnsUsers() {
        Enrollment enrollment1 = Enrollment.builder()
                .courseId(COURSE_ID)
                .userUid("user-1")
                .build();

        Enrollment enrollment2 = Enrollment.builder()
                .courseId(COURSE_ID)
                .userUid("user-2")
                .build();

        User user1 = User.builder()
                .uid("user-1")
                .firstName("John")
                .lastName("Doe")
                .build();

        User user2 = User.builder()
                .uid("user-2")
                .firstName("Jane")
                .lastName("Smith")
                .build();

        when(courseRepository.existsByCourseIdAndInstructorUid(COURSE_ID, INSTRUCTOR_UID))
                .thenReturn(true);
        when(enrollmentRepository.findByCourseId(COURSE_ID))
                .thenReturn(List.of(enrollment1, enrollment2));
        when(userRepository.findByUid("user-1")).thenReturn(Optional.of(user1));
        when(userRepository.findByUid("user-2")).thenReturn(Optional.of(user2));

        List<EnrolledUserResponse> users = courseService.getEnrolledUsers(COURSE_ID, INSTRUCTOR_UID);

        assertThat(users).hasSize(2);
        assertThat(users).extracting(EnrolledUserResponse::getUserUid)
                .containsExactly("user-1", "user-2");
        assertThat(users).extracting(EnrolledUserResponse::getFirstName)
                .containsExactly("John", "Jane");
    }

    @Test
    void getEnrolledUsers_WhenNoEnrollments_ReturnsEmptyList() {
        when(courseRepository.existsByCourseIdAndInstructorUid(COURSE_ID, INSTRUCTOR_UID))
                .thenReturn(true);
        when(enrollmentRepository.findByCourseId(COURSE_ID))
                .thenReturn(List.of());

        List<EnrolledUserResponse> users = courseService.getEnrolledUsers(COURSE_ID, INSTRUCTOR_UID);

        assertThat(users).isEmpty();
    }

    @Test
    void getEnrolledUsers_WhenCourseNotOwned_ReturnsEmptyList() {
        when(courseRepository.existsByCourseIdAndInstructorUid(COURSE_ID, INSTRUCTOR_UID))
                .thenReturn(false);

        List<EnrolledUserResponse> users = courseService.getEnrolledUsers(COURSE_ID, INSTRUCTOR_UID);

        assertThat(users).isEmpty();
        verify(enrollmentRepository, never()).findByCourseId(any());
    }

    @Test
    void getEnrolledUsers_WhenUserNotFoundInDb_FiltersOutNull() {
        Enrollment enrollment1 = Enrollment.builder()
                .courseId(COURSE_ID)
                .userUid("user-1")
                .build();

        Enrollment enrollment2 = Enrollment.builder()
                .courseId(COURSE_ID)
                .userUid("user-missing")
                .build();

        User user1 = User.builder()
                .uid("user-1")
                .firstName("John")
                .lastName("Doe")
                .build();

        when(courseRepository.existsByCourseIdAndInstructorUid(COURSE_ID, INSTRUCTOR_UID))
                .thenReturn(true);
        when(enrollmentRepository.findByCourseId(COURSE_ID))
                .thenReturn(List.of(enrollment1, enrollment2));
        when(userRepository.findByUid("user-1")).thenReturn(Optional.of(user1));
        when(userRepository.findByUid("user-missing")).thenReturn(Optional.empty());

        List<EnrolledUserResponse> users = courseService.getEnrolledUsers(COURSE_ID, INSTRUCTOR_UID);

        assertThat(users).hasSize(1);
        assertThat(users.get(0).getUserUid()).isEqualTo("user-1");
    }

    @Test
    void kickStudent_WhenEnrolled_Success() {
        String studentUid = "student-123";

        when(courseRepository.existsByCourseIdAndInstructorUid(COURSE_ID, INSTRUCTOR_UID))
                .thenReturn(true);
        when(enrollmentRepository.existsByCourseIdAndUserUid(COURSE_ID, studentUid))
                .thenReturn(true);

        boolean removed = courseService.kickStudent(COURSE_ID, studentUid, INSTRUCTOR_UID);

        assertThat(removed).isTrue();
        verify(enrollmentRepository).deleteById(argThat(id ->
                id.getCourseId().equals(COURSE_ID) &&
                        id.getUserUid().equals(studentUid)
        ));
    }

    @Test
    void kickStudent_WhenNotEnrolled_ReturnsFalse() {
        String studentUid = "student-123";

        when(courseRepository.existsByCourseIdAndInstructorUid(COURSE_ID, INSTRUCTOR_UID))
                .thenReturn(true);
        when(enrollmentRepository.existsByCourseIdAndUserUid(COURSE_ID, studentUid))
                .thenReturn(false);

        boolean removed = courseService.kickStudent(COURSE_ID, studentUid, INSTRUCTOR_UID);

        assertThat(removed).isFalse();
        verify(enrollmentRepository, never()).deleteById(any());
    }

    @Test
    void kickStudent_WhenCourseNotOwned_ReturnsFalse() {
        String studentUid = "student-123";

        when(courseRepository.existsByCourseIdAndInstructorUid(COURSE_ID, INSTRUCTOR_UID))
                .thenReturn(false);

        boolean removed = courseService.kickStudent(COURSE_ID, studentUid, INSTRUCTOR_UID);

        assertThat(removed).isFalse();
        verify(enrollmentRepository, never()).existsByCourseIdAndUserUid(any(), any());
        verify(enrollmentRepository, never()).deleteById(any());
    }

    @Test
    void kickStudent_WhenWrongInstructor_ReturnsFalse() {
        String studentUid = "student-123";
        String wrongInstructor = "wrong-instructor";

        when(courseRepository.existsByCourseIdAndInstructorUid(COURSE_ID, wrongInstructor))
                .thenReturn(false);

        boolean removed = courseService.kickStudent(COURSE_ID, studentUid, wrongInstructor);

        assertThat(removed).isFalse();
    }
}
