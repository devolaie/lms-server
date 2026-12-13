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
import ovh.devolaie.lms.database.entity.Submission;
import ovh.devolaie.lms.database.entity.User;
import ovh.devolaie.lms.database.repository.AssignmentRepository;
import ovh.devolaie.lms.database.repository.CourseRepository;
import ovh.devolaie.lms.database.repository.SubmissionRepository;
import ovh.devolaie.lms.database.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DataJpaTest
@ActiveProfiles({"test", "repoTest"})
@TestPropertySource(
        locations = "classpath:application-test.properties"
)
public class SubmissionRepositoryTest {
    @MockitoBean
    private FirebaseAuth firebaseAuth;

    @Autowired
    private SubmissionRepository submissionRepository;

    @Autowired
    private AssignmentRepository assignmentRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private UserRepository userRepository;

    private static final String INSTRUCTOR_UID = "instructor-123";
    private static final String STUDENT_UID = "student-123";

    private Course testCourse;
    private Assignment testAssignment;
    private User testStudent;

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

        testAssignment = Assignment.builder()
                .courseId(testCourse.getCourseId())
                .name("Test Assignment")
                .build();
        testAssignment = assignmentRepository.save(testAssignment);

        testStudent = User.builder()
                .uid(STUDENT_UID)
                .firstName("John")
                .lastName("Doe")
                .build();
        testStudent = userRepository.save(testStudent);
    }

    @Test
    void save_PersistsSubmission() {
        Submission submission = Submission.builder()
                .assignmentId(testAssignment.getAssignmentId())
                .userUid(testStudent.getUid())
                .submittedData("test code")
                .marks(85)
                .submittedAt(LocalDateTime.now())
                .validationResponse("Good work")
                .build();

        Submission saved = submissionRepository.save(submission);

        assertThat(saved).isNotNull();
        assertThat(saved.getSubmissionId()).isNotNull();
        assertThat(saved.getMarks()).isEqualTo(85);
        assertThat(saved.getSubmittedData()).isEqualTo("test code");
    }

    @Test
    void save_AutoSetsSubmittedAt() {
        Submission submission = Submission.builder()
                .assignmentId(testAssignment.getAssignmentId())
                .userUid(testStudent.getUid())
                .submittedData("test code")
                .submittedAt(null)
                .build();

        Submission saved = submissionRepository.save(submission);

        assertThat(saved.getSubmittedAt()).isNotNull();
    }

    @Test
    void findByAssignmentId_ReturnsAllSubmissions() {
        User student1 = User.builder()
                .uid("student-1")
                .firstName("John")
                .lastName("Smith")
                .build();
        testStudent = userRepository.save(student1);

        User student2 = User.builder()
                .uid("student-2")
                .firstName("Jane")
                .lastName("Smith")
                .build();
        testStudent = userRepository.save(student2);

        Submission submission1 = Submission.builder()
                .assignmentId(testAssignment.getAssignmentId())
                .userUid("student-1")
                .build();

        Submission submission2 = Submission.builder()
                .assignmentId(testAssignment.getAssignmentId())
                .userUid("student-2")
                .build();

        submissionRepository.saveAll(List.of(submission1, submission2));

        List<Submission> submissions = submissionRepository.findByAssignmentId(
                testAssignment.getAssignmentId());

        assertThat(submissions).hasSize(2);
    }

    @Test
    void findByAssignmentIdAndUserUid_ReturnsSubmission() {
        Submission submission = Submission.builder()
                .assignmentId(testAssignment.getAssignmentId())
                .userUid(testStudent.getUid())
                .submittedData("test code")
                .build();
        submissionRepository.save(submission);

        Optional<Submission> found = submissionRepository.findByAssignmentIdAndUserUid(
                testAssignment.getAssignmentId(),
                testStudent.getUid()
        );

        assertThat(found).isPresent();
        assertThat(found.get().getSubmittedData()).isEqualTo("test code");
    }

    @Test
    void findByUserUid_ReturnsAllUserSubmissions() {
        Assignment assignment2 = Assignment.builder()
                .courseId(testCourse.getCourseId())
                .name("Assignment 2")
                .build();
        assignment2 = assignmentRepository.save(assignment2);

        Submission submission1 = Submission.builder()
                .assignmentId(testAssignment.getAssignmentId())
                .userUid(testStudent.getUid())
                .build();

        Submission submission2 = Submission.builder()
                .assignmentId(assignment2.getAssignmentId())
                .userUid(testStudent.getUid())
                .build();

        submissionRepository.saveAll(List.of(submission1, submission2));

        List<Submission> submissions = submissionRepository.findByUserUid(testStudent.getUid());

        assertThat(submissions).hasSize(2);
    }

    @Test
    void countByAssignmentId_ReturnsCorrectCount() {
        User student1 = User.builder()
                .uid("student-1")
                .firstName("John")
                .lastName("Smith")
                .build();
        testStudent = userRepository.save(student1);

        User student2 = User.builder()
                .uid("student-2")
                .firstName("Jane")
                .lastName("Smith")
                .build();
        testStudent = userRepository.save(student2);

        Submission submission1 = Submission.builder()
                .assignmentId(testAssignment.getAssignmentId())
                .userUid("student-1")
                .build();

        Submission submission2 = Submission.builder()
                .assignmentId(testAssignment.getAssignmentId())
                .userUid("student-2")
                .build();

        submissionRepository.saveAll(List.of(submission1, submission2));

        int count = submissionRepository.countByAssignmentId(testAssignment.getAssignmentId());

        assertThat(count).isEqualTo(2);
    }

    @Test
    void existsByAssignmentIdAndUserUid_WhenExists_ReturnsTrue() {
        Submission submission = Submission.builder()
                .assignmentId(testAssignment.getAssignmentId())
                .userUid(testStudent.getUid())
                .build();
        submissionRepository.save(submission);

        boolean exists = submissionRepository.existsByAssignmentIdAndUserUid(
                testAssignment.getAssignmentId(),
                testStudent.getUid()
        );

        assertThat(exists).isTrue();
    }

    @Test
    void existsByAssignmentIdAndUserUid_WhenNotExists_ReturnsFalse() {
        boolean exists = submissionRepository.existsByAssignmentIdAndUserUid(
                testAssignment.getAssignmentId(),
                "nonexistent-user"
        );

        assertThat(exists).isFalse();
    }

    @Test
    void deleteByAssignmentId_RemovesAallSubmissions() {
        User student1 = User.builder()
                .uid("student-1")
                .firstName("John")
                .lastName("Smith")
                .build();
        testStudent = userRepository.save(student1);

        User student2 = User.builder()
                .uid("student-2")
                .firstName("Jane")
                .lastName("Smith")
                .build();
        testStudent = userRepository.save(student2);

        Submission submission1 = Submission.builder()
                .assignmentId(testAssignment.getAssignmentId())
                .userUid("student-1")
                .build();

        Submission submission2 = Submission.builder()
                .assignmentId(testAssignment.getAssignmentId())
                .userUid("student-2")
                .build();

        submissionRepository.saveAll(List.of(submission1, submission2));

        submissionRepository.deleteByAssignmentId(testAssignment.getAssignmentId());

        List<Submission> remaining = submissionRepository.findByAssignmentId(
                testAssignment.getAssignmentId());
        assertThat(remaining).isEmpty();
    }

    @Test
    void findBySubmissionIdAndInstructorUid_WhenOwned_ReturnsSubmission() {
        Submission submission = Submission.builder()
                .assignmentId(testAssignment.getAssignmentId())
                .userUid(testStudent.getUid())
                .submittedData("test code")
                .build();
        submission = submissionRepository.save(submission);

        Optional<Submission> found = submissionRepository.findBySubmissionIdAndInstructorUid(
                submission.getSubmissionId(),
                INSTRUCTOR_UID
        );

        assertThat(found).isPresent();
        assertThat(found.get().getSubmittedData()).isEqualTo("test code");
    }

    @Test
    void findBySubmissionIdAndInstructorUid_WhenWrongInstructor_ReturnsEmpty() {
        Submission submission = Submission.builder()
                .assignmentId(testAssignment.getAssignmentId())
                .userUid(testStudent.getUid())
                .build();
        submission = submissionRepository.save(submission);

        Optional<Submission> found = submissionRepository.findBySubmissionIdAndInstructorUid(
                submission.getSubmissionId(),
                "wrong-instructor"
        );

        assertThat(found).isEmpty();
    }

    @Test
    void update_ModifiesSubmission() {
        Submission submission = Submission.builder()
                .assignmentId(testAssignment.getAssignmentId())
                .userUid(testStudent.getUid())
                .submittedData("original code")
                .marks(null)
                .build();
        submission = submissionRepository.save(submission);

        submission.setMarks(90);
        submission.setValidationResponse("Excellent!");
        submissionRepository.save(submission);

        Submission updated = submissionRepository.findById(submission.getSubmissionId()).orElseThrow();
        assertThat(updated.getMarks()).isEqualTo(90);
        assertThat(updated.getValidationResponse()).isEqualTo("Excellent!");
    }

    @Test
    void save_WithNullOptionalFields_Success() {
        Submission submission = Submission.builder()
                .assignmentId(testAssignment.getAssignmentId())
                .userUid(testStudent.getUid())
                .submittedData("code")
                .marks(null)
                .validationResponse(null)
                .build();
        Submission saved = submissionRepository.save(submission);

        assertThat(saved.getMarks()).isNull();
        assertThat(saved.getValidationResponse()).isNull();
    }

    @Test
    void uniqueConstraint_PreventsDuplicateSubmissions() {
        Submission submission1 = Submission.builder()
                .assignmentId(testAssignment.getAssignmentId())
                .userUid(testStudent.getUid())
                .submittedData("first submission")
                .build();
        submissionRepository.save(submission1);

        Submission submission2 = Submission.builder()
                .assignmentId(testAssignment.getAssignmentId())
                .userUid(testStudent.getUid())
                .submittedData("second submission")
                .build();

        assertThrows(
                Exception.class,
                () -> {
                    submissionRepository.save(submission2);
                    submissionRepository.flush();
                }
        );
    }
}
