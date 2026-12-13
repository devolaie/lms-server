package ovh.devolaie.lms.repository;

import com.google.firebase.auth.FirebaseAuth;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import ovh.devolaie.lms.database.entity.Assignment;
import ovh.devolaie.lms.database.entity.Course;
import ovh.devolaie.lms.database.entity.User;
import ovh.devolaie.lms.database.repository.AssignmentRepository;
import ovh.devolaie.lms.database.repository.CourseRepository;
import ovh.devolaie.lms.database.repository.UserRepository;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles({"test", "repoTest"})
@TestPropertySource(
        locations = "classpath:application-test.properties"
)
public class AssignmentRepositoryTest {
    @MockitoBean
    private FirebaseAuth firebaseAuth;

    @Autowired
    private AssignmentRepository assignmentRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private UserRepository userRepository;

    private static final String INSTRUCTOR_UID = "instructor-123";
    private Course testCourse;

    @BeforeEach
    void setup() {
        User instructor = User.builder()
                .uid(INSTRUCTOR_UID)
                .firstName("Test")
                .lastName("Instructor")
                .build();
        userRepository.save(instructor);

        testCourse = Course.builder()
                .instructorUid(INSTRUCTOR_UID)
                .name("Java 101")
                .build();
        testCourse = courseRepository.save(testCourse);
    }

    @Test
    void save_PersistsAssignment() {
        Assignment assignment = Assignment.builder()
                .courseId(testCourse.getCourseId())
                .name("Array Basics")
                .description("Learn about arrays")
                .inputData("input.txt")
                .outputData("output.txt")
                .sim("array_sim")
                .orderNum(1)
                .build();

        Assignment saved = assignmentRepository.save(assignment);

        assertThat(saved).isNotNull();
        assertThat(saved.getAssignmentId()).isNotNull();
        assertThat(saved.getName()).isEqualTo("Array Basics");
        assertThat(saved.getCourseId()).isEqualTo(testCourse.getCourseId());
        assertThat(saved.getOrderNum()).isEqualTo(1);
    }

    @Test
    void findByCourseId_ReturnsAllAssignments() {
        Assignment assignment1 = Assignment.builder()
                .courseId(testCourse.getCourseId())
                .name("Assignment 1")
                .orderNum(2)
                .build();

        Assignment assignment2 = Assignment.builder()
                .courseId(testCourse.getCourseId())
                .name("Assignment 2")
                .orderNum(1)
                .build();

        assignmentRepository.saveAll(List.of(assignment1, assignment2));

        List<Assignment> assignments = assignmentRepository.findByCourseId(testCourse.getCourseId());

        assertThat(assignments).hasSize(2);
        assertThat(assignments).extracting(Assignment::getName)
                .containsExactlyInAnyOrder("Assignment 1", "Assignment 2");
    }

    @Test
    void findByCourseIdOrderByOrderNum_ReturnsOrderedAssignments() {
        Assignment assignment1 = Assignment.builder()
                .courseId(testCourse.getCourseId())
                .name("Assignment 1")
                .orderNum(2)
                .build();

        Assignment assignment2 = Assignment.builder()
                .courseId(testCourse.getCourseId())
                .name("Assignment 2")
                .orderNum(1)
                .build();

        Assignment assignment3 = Assignment.builder()
                .courseId(testCourse.getCourseId())
                .name("Assignment 3")
                .orderNum(3)
                .build();

        assignmentRepository.saveAll(List.of(assignment1, assignment2, assignment3));

        List<Assignment> assignments =
                assignmentRepository.findByCourseIdOrderByOrderNum(testCourse.getCourseId());

        assertThat(assignments).hasSize(3);
        assertThat(assignments).extracting(Assignment::getName)
                .containsExactly("Assignment 2", "Assignment 1", "Assignment 3");
    }

    @Test
    void findByAssignmentIdAndInstructorUid_WhenOwned_ReturnsAssignment() {
        Assignment assignment = Assignment.builder()
                .courseId(testCourse.getCourseId())
                .name("Test Assignment")
                .build();
        assignment = assignmentRepository.save(assignment);

        Optional<Assignment> found = assignmentRepository.findByAssignmentIdAndInstructorUid(
                assignment.getAssignmentId(), INSTRUCTOR_UID);

        assertThat(found).isPresent();
        assertThat(found.get().getName()).isEqualTo("Test Assignment");
    }

    @Test
    void findByAssignmentIdAndInstructorUid_WhenWrongInstructor_ReturnsEmpty() {
        Assignment assignment = Assignment.builder()
                .courseId(testCourse.getCourseId())
                .name("Test Assignment")
                .build();
        assignment = assignmentRepository.save(assignment);

        Optional<Assignment> found = assignmentRepository.findByAssignmentIdAndInstructorUid(
                assignment.getAssignmentId(), "wrong-instructor");

        assertThat(found).isEmpty();
    }

    @Test
    void findByAssignmentIdAndInstructorUid_WhenNotExists_ReturnsEmpty() {
        Optional<Assignment> found = assignmentRepository.findByAssignmentIdAndInstructorUid(
                999L, INSTRUCTOR_UID);

        assertThat(found).isEmpty();
    }

    @Test
    void countByCourseId_ReturnsCorrectCount() {
        Assignment assignment1 = Assignment.builder()
                .courseId(testCourse.getCourseId())
                .name("Assignment 1")
                .build();

        Assignment assignment2 = Assignment.builder()
                .courseId(testCourse.getCourseId())
                .name("Assignment 2")
                .build();

        assignmentRepository.saveAll(List.of(assignment1, assignment2));

        int count = assignmentRepository.countByCourseId(testCourse.getCourseId());

        assertThat(count).isEqualTo(2);
    }

    @Test
    void countByCourseId_WhenNoAssignments_ReturnsZero() {
        int count = assignmentRepository.countByCourseId(testCourse.getCourseId());

        assertThat(count).isZero();
    }

    @Test
    void deleteByCourseId_RemovesAllAssignments() {
        Assignment assignment1 = Assignment.builder()
                .courseId(testCourse.getCourseId())
                .name("Assignment 1")
                .build();

        Assignment assignment2 = Assignment.builder()
                .courseId(testCourse.getCourseId())
                .name("Assignment 2")
                .build();

        assignmentRepository.saveAll(List.of(assignment1, assignment2));

        assignmentRepository.deleteByCourseId(testCourse.getCourseId());

        List<Assignment> remaining = assignmentRepository.findByCourseId(testCourse.getCourseId());
        assertThat(remaining).isEmpty();
    }

    @Test
    void update_ModifiesAssignment() {
        Assignment assignment = Assignment.builder()
                .courseId(testCourse.getCourseId())
                .name("Original Name")
                .description("Original Description")
                .orderNum(1)
                .build();
        assignment = assignmentRepository.save(assignment);

        assignment.setName("Updated Name");
        assignment.setDescription("Updated Description");
        assignment.setOrderNum(2);
        assignmentRepository.save(assignment);

        Assignment updated = assignmentRepository.findById(assignment.getAssignmentId()).orElseThrow();
        assertThat(updated.getName()).isEqualTo("Updated Name");
        assertThat(updated.getDescription()).isEqualTo("Updated Description");
        assertThat(updated.getOrderNum()).isEqualTo(2);
    }

    @Test
    void delete_RemovesAssignment() {
        Assignment assignment = Assignment.builder()
                .courseId(testCourse.getCourseId())
                .name("To Delete")
                .build();
        assignment = assignmentRepository.save(assignment);

        assignmentRepository.deleteById(assignment.getAssignmentId());

        Optional<Assignment> deleted = assignmentRepository.findById(assignment.getAssignmentId());
        assertThat(deleted).isEmpty();
    }

    @Test
    void save_WithNullOptionalFields_Success() {
        Assignment assignment = Assignment.builder()
                .courseId(testCourse.getCourseId())
                .name("Minimal Assignment")
                .description(null)
                .inputData(null)
                .outputData(null)
                .sim(null)
                .orderNum(null)
                .build();

        Assignment saved = assignmentRepository.save(assignment);

        assertThat(saved.getDescription()).isNull();
        assertThat(saved.getOrderNum()).isNull();
    }

    @Test
    void findByCourseIdOrderByOrderNum_WithNullOrderNums_HandlesGracefully() {
        Assignment assignment1 = Assignment.builder()
                .courseId(testCourse.getCourseId())
                .name("Assignment 1")
                .orderNum(1)
                .build();

        Assignment assignment2 = Assignment.builder()
                .courseId(testCourse.getCourseId())
                .name("Assignment 2")
                .orderNum(null)
                .build();

        assignmentRepository.saveAll(List.of(assignment1, assignment2));

        List<Assignment> assignments =
                assignmentRepository.findByCourseIdOrderByOrderNum(testCourse.getCourseId());

        assertThat(assignments).hasSize(2);
    }
}
