package ovh.devolaie.lms.repository;

import com.google.firebase.auth.FirebaseAuth;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import ovh.devolaie.lms.database.data.EnrollmentId;
import ovh.devolaie.lms.database.entity.Course;
import ovh.devolaie.lms.database.entity.Enrollment;
import ovh.devolaie.lms.database.entity.User;
import ovh.devolaie.lms.database.repository.CourseRepository;
import ovh.devolaie.lms.database.repository.EnrollmentRepository;
import ovh.devolaie.lms.database.repository.UserRepository;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles({"repoTest"})
@TestPropertySource(
        locations = "classpath:application-test.properties"
)
public class EnrollmentRepositoryTest {
    @MockitoBean
    private FirebaseAuth firebaseAuth;

    @Autowired
    private EnrollmentRepository enrollmentRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private UserRepository userRepository;

    private Course testCourse;
    private User testUser1;
    private User testUser2;

    @BeforeEach
    void setup() {
        User instructor = User.builder()
                .uid("instructor-123")
                .firstName("Test")
                .lastName("Instructor")
                .build();
        userRepository.save(instructor);

        testCourse = Course.builder()
                .instructorUid("instructor-123")
                .name("Java 101")
                .build();
        testCourse = courseRepository.save(testCourse);

        testUser1 = User.builder()
                .uid("user-1")
                .firstName("John")
                .lastName("Doe")
                .build();
        testUser1 = userRepository.save(testUser1);

        testUser2 = User.builder()
                .uid("user-2")
                .firstName("Jane")
                .lastName("Smith")
                .build();
        testUser2 = userRepository.save(testUser2);
    }

    @Test
    void save_PersistsEnrollment() {
        Enrollment enrollment = Enrollment.builder()
                .courseId(testCourse.getCourseId())
                .userUid(testUser1.getUid())
                .build();

        Enrollment saved = enrollmentRepository.save(enrollment);

        assertThat(saved).isNotNull();
        assertThat(saved.getCourseId()).isEqualTo(testCourse.getCourseId());
        assertThat(saved.getUserUid()).isEqualTo(testUser1.getUid());
    }

    @Test
    void findByCourseId_ReturnsAllEnrollments() {
        Enrollment enrollment1 = Enrollment.builder()
                .courseId(testCourse.getCourseId())
                .userUid(testUser1.getUid())
                .build();

        Enrollment enrollment2 = Enrollment.builder()
                .courseId(testCourse.getCourseId())
                .userUid(testUser2.getUid())
                .build();

        enrollmentRepository.saveAll(List.of(enrollment1, enrollment2));

        List<Enrollment> enrollments = enrollmentRepository.findByCourseId(testCourse.getCourseId());

        assertThat(enrollments).hasSize(2);
        assertThat(enrollments).extracting(Enrollment::getUserUid)
                .containsExactlyInAnyOrder("user-1", "user-2");
    }

    @Test
    void findByCourseId_WhenNoEnrollments_ReturnsEmptyList() {
        List<Enrollment> enrollments = enrollmentRepository.findByCourseId(999L);

        assertThat(enrollments).isEmpty();
    }

    @Test
    void countByCourseId_ReturnsCorrectCount() {
        Enrollment enrollment1 = Enrollment.builder()
                .courseId(testCourse.getCourseId())
                .userUid(testUser1.getUid())
                .build();

        Enrollment enrollment2 = Enrollment.builder()
                .courseId(testCourse.getCourseId())
                .userUid(testUser2.getUid())
                .build();

        enrollmentRepository.saveAll(List.of(enrollment1, enrollment2));

        int count = enrollmentRepository.countByCourseId(testCourse.getCourseId());

        assertThat(count).isEqualTo(2);
    }

    @Test
    void countByCourseId_WhenNoEnrollments_ReturnsZero() {
        int count = enrollmentRepository.countByCourseId(testCourse.getCourseId());

        assertThat(count).isZero();
    }

    @Test
    void findByUserUid_ReturnsAllUserEnrollments() {
        Course course1 = Course.builder()
                .instructorUid("instructor-123")
                .name("Java 101")
                .build();
        course1 = courseRepository.save(course1);

        Course course2 = Course.builder()
                .instructorUid("instructor-123")
                .name("Python 101")
                .build();
        course2 = courseRepository.save(course2);

        Enrollment enrollment1 = Enrollment.builder()
                .courseId(course1.getCourseId())
                .userUid(testUser1.getUid())
                .build();

        Enrollment enrollment2 = Enrollment.builder()
                .courseId(course2.getCourseId())
                .userUid(testUser1.getUid())
                .build();

        enrollmentRepository.saveAll(List.of(enrollment1, enrollment2));

        List<Enrollment> enrollments = enrollmentRepository.findByUserUid(testUser1.getUid());

        assertThat(enrollments).hasSize(2);
    }

    @Test
    void existsByCourseIdAndUserUid_WhenExists_ReturnsTrue() {
        Enrollment enrollment = Enrollment.builder()
                .courseId(testCourse.getCourseId())
                .userUid(testUser1.getUid())
                .build();
        enrollmentRepository.save(enrollment);

        boolean exists = enrollmentRepository.existsByCourseIdAndUserUid(
                testCourse.getCourseId(), testUser1.getUid());

        assertThat(exists).isTrue();
    }

    @Test
    void existsByCourseIdAndUserUid_WhenNotExists_ReturnsFalse() {
        boolean exists = enrollmentRepository.existsByCourseIdAndUserUid(
                testCourse.getCourseId(), "nonexistent-user");

        assertThat(exists).isFalse();
    }

    @Test
    void deleteByCourseId_RemovesAllEnrollments() {
        Enrollment enrollment1 = Enrollment.builder()
                .courseId(testCourse.getCourseId())
                .userUid(testUser1.getUid())
                .build();

        Enrollment enrollment2 = Enrollment.builder()
                .courseId(testCourse.getCourseId())
                .userUid(testUser2.getUid())
                .build();

        enrollmentRepository.saveAll(List.of(enrollment1, enrollment2));

        enrollmentRepository.deleteByCourseId(testCourse.getCourseId());

        List<Enrollment> remaining = enrollmentRepository.findByCourseId(testCourse.getCourseId());
        assertThat(remaining).isEmpty();
    }

    @Test
    void deleteByCourseId_WhenNoEnrollments_DoesNothing() {
        enrollmentRepository.deleteByCourseId(999L);
    }

    @Test
    void save_DuplicateEnrollment_UpdatesExisting() {
        Enrollment enrollment = Enrollment.builder()
                .courseId(testCourse.getCourseId())
                .userUid(testUser1.getUid())
                .build();
        enrollmentRepository.save(enrollment);

        Enrollment duplicate = Enrollment.builder()
                .courseId(testCourse.getCourseId())
                .userUid(testUser1.getUid())
                .build();
        enrollmentRepository.save(duplicate);

        List<Enrollment> enrollments = enrollmentRepository.findByCourseId(testCourse.getCourseId());
        assertThat(enrollments).hasSize(1);
    }

    @Test
    void deleteById_RemovesSpecificEnrollment() {
        Enrollment enrollment1 = Enrollment.builder()
                .courseId(testCourse.getCourseId())
                .userUid(testUser1.getUid())
                .build();

        Enrollment enrollment2 = Enrollment.builder()
                .courseId(testCourse.getCourseId())
                .userUid(testUser2.getUid())
                .build();

        enrollmentRepository.saveAll(List.of(enrollment1, enrollment2));

        enrollmentRepository.deleteById(new EnrollmentId(
                testCourse.getCourseId(), testUser1.getUid()));

        List<Enrollment> remaining = enrollmentRepository.findByCourseId(testCourse.getCourseId());
        assertThat(remaining).hasSize(1);
        assertThat(remaining.get(0).getUserUid()).isEqualTo(testUser2.getUid());
    }
}
