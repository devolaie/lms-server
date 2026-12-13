package ovh.devolaie.lms.repository;

import com.google.firebase.auth.FirebaseAuth;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import ovh.devolaie.lms.database.entity.Course;
import ovh.devolaie.lms.database.entity.User;
import ovh.devolaie.lms.database.repository.CourseRepository;
import ovh.devolaie.lms.database.repository.UserRepository;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles({"repoTest"})
@TestPropertySource(
        locations = "classpath:application-test.properties"
)
public class CourseRepositoryTest {
    @MockitoBean
    private FirebaseAuth firebaseAuth;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private UserRepository userRepository;

    private static final String INSTRUCTOR_UID = "instructor-123";
    private static final String OTHER_INSTRUCTOR_UID = "other-instructor";

    @BeforeEach
    void setup() {
        User instructor = User.builder()
                .uid(INSTRUCTOR_UID)
                .firstName("Test")
                .lastName("Instructor")
                .build();
        userRepository.save(instructor);

        User otherInstructor = User.builder()
                .uid(OTHER_INSTRUCTOR_UID)
                .firstName("Other")
                .lastName("Instructor")
                .build();
        userRepository.save(otherInstructor);
    }

    @Test
    void save_persistsCourse() {
        Course course = Course.builder()
                .instructorUid(INSTRUCTOR_UID)
                .name("Java 101")
                .description("Introduction to Java")
                .passcode("JAVA2024")
                .build();

        Course saved = courseRepository.save(course);

        assertThat(saved).isNotNull();
        assertThat(saved.getCourseId()).isNotNull();
        assertThat(saved.getInstructorUid()).isEqualTo(INSTRUCTOR_UID);
        assertThat(saved.getName()).isEqualTo("Java 101");
        assertThat(saved.getDescription()).isEqualTo("Introduction to Java");
        assertThat(saved.getPasscode()).isEqualTo("JAVA2024");
    }

    @Test
    void findByInstructorUid_ReturnsAllCourses() {
        Course course1 = Course.builder()
                .instructorUid(INSTRUCTOR_UID)
                .name("Java 101")
                .build();

        Course course2 = Course.builder()
                .instructorUid(INSTRUCTOR_UID)
                .name("Python 101")
                .build();

        Course otherInstructorCourse = Course.builder()
                .instructorUid(OTHER_INSTRUCTOR_UID)
                .name("C++ 101")
                .build();

        courseRepository.saveAll(List.of(course1, course2, otherInstructorCourse));

        List<Course> courses = courseRepository.findByInstructorUid(INSTRUCTOR_UID);

        assertThat(courses).hasSize(2);
        assertThat(courses).extracting(Course::getName)
                .containsExactlyInAnyOrder("Java 101", "Python 101");
    }

    @Test
    void findByInstructorUid_WhenNoCourses_ReturnsEmptyList() {
        List<Course> courses = courseRepository.findByInstructorUid("nonexistent-instructor");

        assertThat(courses).isEmpty();
    }

    @Test
    void findByCourseIdAndInstructorUid_WhenExists_ReturnsCourse() {
        Course course = Course.builder()
                .instructorUid(INSTRUCTOR_UID)
                .name("Java 101")
                .build();

        Course saved = courseRepository.save(course);

        Optional<Course> found = courseRepository.findByCourseIdAndInstructorUid(
                saved.getCourseId(), INSTRUCTOR_UID);

        assertThat(found).isPresent();
        assertThat(found.get().getName()).isEqualTo("Java 101");
    }

    @Test
    void findByCourseIdAndInstructorUid_WhenWrongInstructor_ReturnsEmpty() {
        Course course = Course.builder()
                .instructorUid(INSTRUCTOR_UID)
                .name("Java 101")
                .build();

        Course saved = courseRepository.save(course);

        Optional<Course> found = courseRepository.findByCourseIdAndInstructorUid(
                saved.getCourseId(), "wrong-instructor");

        assertThat(found).isEmpty();
    }

    @Test
    void findByCourseIdAndInstructorUid_WhenCourseNotExists_ReturnsEmpty() {
        Optional<Course> found = courseRepository.findByCourseIdAndInstructorUid(
                999L, INSTRUCTOR_UID);

        assertThat(found).isEmpty();
    }

    @Test
    void existsByCourseIdAndInstructorUid_WhenExists_ReturnsTrue() {
        Course course = Course.builder()
                .instructorUid(INSTRUCTOR_UID)
                .name("Java 101")
                .build();

        Course saved = courseRepository.save(course);

        boolean exists = courseRepository.existsByCourseIdAndInstructorUid(
                saved.getCourseId(), INSTRUCTOR_UID);

        assertThat(exists).isTrue();
    }

    @Test
    void existsByCourseIdAndInstructorUid_WhenWrongInstructor_ReturnsFalse() {
        Course course = Course.builder()
                .instructorUid(INSTRUCTOR_UID)
                .name("Java 101")
                .build();

        Course saved = courseRepository.save(course);

        boolean exists = courseRepository.existsByCourseIdAndInstructorUid(
                saved.getCourseId(), "wrong-instructor");

        assertThat(exists).isFalse();
    }

    @Test
    void existsByCourseIdAndInstructorUid_WhenNotExists_ReturnsFalse() {
        boolean exists = courseRepository.existsByCourseIdAndInstructorUid(
                999L, INSTRUCTOR_UID);

        assertThat(exists).isFalse();
    }

    @Test
    void update_ModifiesCourse() {
        Course course = Course.builder()
                .instructorUid(INSTRUCTOR_UID)
                .name("Java 101")
                .description("Original description")
                .build();

        Course saved = courseRepository.save(course);

        saved.setName("Java 102");
        saved.setDescription("Updated description");
        courseRepository.save(saved);

        Course updated = courseRepository.findById(saved.getCourseId()).orElseThrow();
        assertThat(updated.getName()).isEqualTo("Java 102");
        assertThat(updated.getDescription()).isEqualTo("Updated description");
    }

    @Test
    void delete_RemovesCourse() {
        Course course = Course.builder()
                .instructorUid(INSTRUCTOR_UID)
                .name("Java 101")
                .build();

        Course saved = courseRepository.save(course);

        courseRepository.deleteById(saved.getCourseId());

        Optional<Course> deleted = courseRepository.findById(saved.getCourseId());
        assertThat(deleted).isEmpty();
    }

    @Test
    void findAll_ReturnsAllCourses() {
        Course course1 = Course.builder()
                .instructorUid(INSTRUCTOR_UID)
                .name("Java 101")
                .build();

        Course course2 = Course.builder()
                .instructorUid(OTHER_INSTRUCTOR_UID)
                .name("Python 101")
                .build();

        courseRepository.saveAll(List.of(course1, course2));

        List<Course> allCourses = courseRepository.findAll();

        assertThat(allCourses).hasSize(2);
    }

    @Test
    void count_ReturnsCorrectNumber() {
        Course course1 = Course.builder()
                .instructorUid(INSTRUCTOR_UID)
                .name("Java 101")
                .build();

        Course course2 = Course.builder()
                .instructorUid(INSTRUCTOR_UID)
                .name("Python 101")
                .build();

        courseRepository.saveAll(List.of(course1, course2));

        long count = courseRepository.count();

        assertThat(count).isEqualTo(2);
    }

    @Test
    void save_WithNullDescription_Success() {
        Course course = Course.builder()
                .instructorUid(INSTRUCTOR_UID)
                .name("Java 101")
                .description(null)
                .build();

        Course saved = courseRepository.save(course);

        assertThat(saved.getDescription()).isNull();
    }

    @Test
    void save_WithNullPasscode_Success() {
        Course course = Course.builder()
                .instructorUid(INSTRUCTOR_UID)
                .name("Java 101")
                .passcode(null)
                .build();

        Course saved = courseRepository.save(course);

        assertThat(saved.getPasscode()).isNull();
    }
}
