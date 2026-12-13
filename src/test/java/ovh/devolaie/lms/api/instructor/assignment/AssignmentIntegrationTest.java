package ovh.devolaie.lms.api.instructor.assignment;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.firebase.auth.FirebaseAuth;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ovh.devolaie.lms.database.dto.request.CreateAssignmentRequest;
import ovh.devolaie.lms.database.dto.request.UpdateAssignmentRequest;
import ovh.devolaie.lms.database.entity.Assignment;
import ovh.devolaie.lms.database.entity.Course;
import ovh.devolaie.lms.database.entity.User;
import ovh.devolaie.lms.database.repository.AssignmentRepository;
import ovh.devolaie.lms.database.repository.CourseRepository;
import ovh.devolaie.lms.database.repository.UserRepository;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static ovh.devolaie.lms.util.user.TestSecurityUtils.mockInstructor;

@SpringBootTest
@ActiveProfiles({"test", "assignmentTest"})
@TestPropertySource(
        locations = "classpath:application-test.properties"
)
@AutoConfigureMockMvc
public class AssignmentIntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AssignmentRepository assignmentRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private UserRepository userRepository;

    @MockitoBean
    private FirebaseAuth firebaseAuth;

    private static final String INSTRUCTOR_UID = "instructor-integration";
    private static final String OTHER_INSTRUCTOR_UID = "other-instructor";

    private Course testCourse;

    @BeforeEach
    void setup() {
        assignmentRepository.deleteAll();
        courseRepository.deleteAll();
        userRepository.deleteAll();

        User instructor = User.builder()
                .uid(INSTRUCTOR_UID)
                .firstName("Test")
                .lastName("Instructor")
                .build();
        userRepository.save(instructor);

        User other_instructor = User.builder()
                .uid(OTHER_INSTRUCTOR_UID)
                .firstName("Other")
                .lastName("Instructor")
                .build();
        userRepository.save(other_instructor);

        testCourse = Course.builder()
                .instructorUid(INSTRUCTOR_UID)
                .name("Java 101")
                .description("Introduction to Java")
                .build();
        testCourse = courseRepository.save(testCourse);
    }

    @AfterEach
    void teardown() {
        assignmentRepository.deleteAll();
        courseRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void createAssignment_WithValidData_SavesToDatabase() throws Exception {
        CreateAssignmentRequest request = CreateAssignmentRequest.builder()
                .name("Array Basics")
                .description("Learn about arrays")
                .inputData("input.txt")
                .outputData("output.txt")
                .sim("array_sim")
                .orderNum(1)
                .build();

        mockMvc.perform(post("/api/v1/instructor/courses/{courseId}/assignments", testCourse.getCourseId())
                        .with(mockInstructor(INSTRUCTOR_UID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.assignmentId").exists())
                .andExpect(jsonPath("$.name").value("Array Basics"))
                .andExpect(jsonPath("$.description").value("Learn about arrays"))
                .andExpect(jsonPath("$.sim").value("array_sim"))
                .andExpect(jsonPath("$.orderNum").value(1))
                .andExpect(jsonPath("$.inputData").doesNotExist())
                .andExpect(jsonPath("$.outputData").doesNotExist());

        List<Assignment> assignments = assignmentRepository.findByCourseId(testCourse.getCourseId());
        assertThat(assignments).hasSize(1);
        assertThat(assignments.get(0).getName()).isEqualTo("Array Basics");
        assertThat(assignments.get(0).getInputData()).isEqualTo("input.txt");
        assertThat(assignments.get(0).getOutputData()).isEqualTo("output.txt");
    }

    @Test
    void createAssignment_ForNonOwnedCourse_ReturnsNotFound() throws Exception {
        Course otherCourse = Course.builder()
                .instructorUid(OTHER_INSTRUCTOR_UID)
                .name("Python 101")
                .build();
        otherCourse = courseRepository.save(otherCourse);

        CreateAssignmentRequest request = CreateAssignmentRequest.builder()
                .name("Hacked Assignment")
                .build();

        mockMvc.perform(post("/api/v1/instructor/courses/{courseId}/assignments", otherCourse.getCourseId())
                        .with(mockInstructor(INSTRUCTOR_UID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());

        List<Assignment> assignments = assignmentRepository.findByCourseId(otherCourse.getCourseId());
        assertThat(assignments).isEmpty();
    }

    @Test
    void createAssignment_WithInvalidData_ReturnsBadRequest() throws Exception {
        CreateAssignmentRequest request = CreateAssignmentRequest.builder()
                .description("Test description")
                .build();

        mockMvc.perform(post("/api/v1/instructor/courses/{courseId}/assignments", testCourse.getCourseId())
                        .with(mockInstructor(INSTRUCTOR_UID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        assertThat(assignmentRepository.count()).isZero();
    }

    @Test
    void getAllAssignments_ReturnsOrderedList() throws Exception {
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

        mockMvc.perform(get("/api/v1/instructor/courses/{courseId}/assignments", testCourse.getCourseId())
                        .with(mockInstructor(INSTRUCTOR_UID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].name").value("Assignment 2"))
                .andExpect(jsonPath("$[1].name").value("Assignment 1"))
                .andExpect(jsonPath("$[2].name").value("Assignment 3"));
    }

    @Test
    void getAllAssignments_ForNonOwnedCourse_ReturnsEmptyList() throws Exception {
        Course otherCourse = Course.builder()
                .instructorUid(OTHER_INSTRUCTOR_UID)
                .name("Python 101")
                .build();
        otherCourse = courseRepository.save(otherCourse);

        Assignment assignment = Assignment.builder()
                .courseId(otherCourse.getCourseId())
                .name("Secret Assignment")
                .build();
        assignmentRepository.save(assignment);

        mockMvc.perform(get("/api/v1/instructor/courses/{courseId}/assignments", otherCourse.getCourseId())
                        .with(mockInstructor(INSTRUCTOR_UID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void getAllAssignments_WhenNoAssignments_ReturnsEmptyList() throws Exception {
        mockMvc.perform(get("/api/v1/instructor/courses/{courseId}/assignments", testCourse.getCourseId())
                        .with(mockInstructor(INSTRUCTOR_UID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void getAssignment_WhenOwned_ReturnsAssignment() throws Exception {
        Assignment assignment = Assignment.builder()
                .courseId(testCourse.getCourseId())
                .name("Test Assignment")
                .description("Test description")
                .inputData("input.txt")
                .outputData("output.txt")
                .sim("test_sim")
                .orderNum(1)
                .build();
        assignment = assignmentRepository.save(assignment);

        mockMvc.perform(get("/api/v1/instructor/courses/{courseId}/assignments/{assignmentId}",
                        testCourse.getCourseId(), assignment.getAssignmentId())
                        .with(mockInstructor(INSTRUCTOR_UID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assignmentId").value(assignment.getAssignmentId()))
                .andExpect(jsonPath("$.name").value("Test Assignment"))
                .andExpect(jsonPath("$.description").value("Test description"))
                .andExpect(jsonPath("$.sim").value("test_sim"))
                .andExpect(jsonPath("$.inputData").doesNotExist())
                .andExpect(jsonPath("$.outputData").doesNotExist());
    }

    @Test
    void getAssignment_WhenNotOwned_ReturnsNotFound() throws Exception {
        Course otherCourse = Course.builder()
                .instructorUid(OTHER_INSTRUCTOR_UID)
                .name("Python 101")
                .build();
        otherCourse = courseRepository.save(otherCourse);

        Assignment assignment = Assignment.builder()
                .courseId(otherCourse.getCourseId())
                .name("Secret Assignment")
                .build();
        assignment = assignmentRepository.save(assignment);

        mockMvc.perform(get("/api/v1/instructor/courses/{courseId}/assignments/{assignmentId}",
                        otherCourse.getCourseId(), assignment.getAssignmentId())
                        .with(mockInstructor(INSTRUCTOR_UID)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void getAssignment_WhenDoesNotExist_ReturnsNotFound() throws Exception {
        mockMvc.perform(get("/api/v1/instructor/courses/{courseId}/assignments/{assignmentId}",
                        testCourse.getCourseId(), 999L)
                        .with(mockInstructor(INSTRUCTOR_UID)))
                .andExpect(status().isNotFound());
    }

    @Test
    void updateAssignment_WhenOwned_UpdatesInDatabase() throws Exception {
        Assignment assignment = Assignment.builder()
                .courseId(testCourse.getCourseId())
                .name("Original Name")
                .description("Original Description")
                .orderNum(1)
                .build();
        assignment = assignmentRepository.save(assignment);

        UpdateAssignmentRequest request = UpdateAssignmentRequest.builder()
                .name("Updated Name")
                .description("Updated Description")
                .inputData("new_input.txt")
                .outputData("new_output.txt")
                .sim("new_sim")
                .orderNum(2)
                .build();

        mockMvc.perform(put("/api/v1/instructor/courses/{courseId}/assignments/{assignmentId}",
                        testCourse.getCourseId(), assignment.getAssignmentId())
                        .with(mockInstructor(INSTRUCTOR_UID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated Name"))
                .andExpect(jsonPath("$.description").value("Updated Description"))
                .andExpect(jsonPath("$.sim").value("new_sim"))
                .andExpect(jsonPath("$.orderNum").value(2))
                .andExpect(jsonPath("$.inputData").doesNotExist())
                .andExpect(jsonPath("$.outputData").doesNotExist());

        Assignment updated = assignmentRepository.findById(assignment.getAssignmentId()).orElseThrow();
        assertThat(updated.getName()).isEqualTo("Updated Name");
        assertThat(updated.getDescription()).isEqualTo("Updated Description");
        assertThat(updated.getInputData()).isEqualTo("new_input.txt");
        assertThat(updated.getOutputData()).isEqualTo("new_output.txt");
        assertThat(updated.getOrderNum()).isEqualTo(2);
    }

    @Test
    void updateAssignment_WhenNotOwned_ReturnsNotFound() throws Exception {
        Course otherCourse = Course.builder()
                .instructorUid(OTHER_INSTRUCTOR_UID)
                .name("Python 101")
                .build();
        otherCourse = courseRepository.save(otherCourse);

        Assignment assignment = Assignment.builder()
                .courseId(otherCourse.getCourseId())
                .name("Original Name")
                .build();
        assignment = assignmentRepository.save(assignment);

        UpdateAssignmentRequest request = UpdateAssignmentRequest.builder()
                .name("Hacked Name")
                .build();

        mockMvc.perform(put("/api/v1/instructor/courses/{courseId}/assignments/{assignmentId}",
                        otherCourse.getCourseId(), assignment.getAssignmentId())
                        .with(mockInstructor(INSTRUCTOR_UID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());

        Assignment unchanged = assignmentRepository.findById(assignment.getAssignmentId()).orElseThrow();
        assertThat(unchanged.getName()).isEqualTo("Original Name");
    }

    @Test
    void deleteAssignment_WhenOwned_RemovesFromDatabase() throws Exception {
        Assignment assignment = Assignment.builder()
                .courseId(testCourse.getCourseId())
                .name("To Delete")
                .build();
        assignment = assignmentRepository.save(assignment);

        Long assignmentId = assignment.getAssignmentId();

        mockMvc.perform(delete("/api/v1/instructor/courses/{courseId}/assignments/{assignmentId}",
                        testCourse.getCourseId(), assignmentId)
                        .with(mockInstructor(INSTRUCTOR_UID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").exists());

        Optional<Assignment> deleted = assignmentRepository.findById(assignmentId);
        assertThat(deleted).isEmpty();
    }

    @Test
    void deleteAssignment_WhenNotOwned_ReturnsNotFound() throws Exception {
        Course otherCourse = Course.builder()
                .instructorUid(OTHER_INSTRUCTOR_UID)
                .name("Python 101")
                .build();
        otherCourse = courseRepository.save(otherCourse);

        Assignment assignment = Assignment.builder()
                .courseId(otherCourse.getCourseId())
                .name("Protected Assignment")
                .build();
        assignment = assignmentRepository.save(assignment);

        Long assignmentId = assignment.getAssignmentId();

        mockMvc.perform(delete("/api/v1/instructor/courses/{courseId}/assignments/{assignmentId}",
                        otherCourse.getCourseId(), assignmentId)
                        .with(mockInstructor(INSTRUCTOR_UID)))
                .andExpect(status().isNotFound());

        Optional<Assignment> stillExists = assignmentRepository.findById(assignmentId);
        assertThat(stillExists).isPresent();
    }

    @Test
    void deleteAssignment_WhenDoesNotExist_ReturnsNotFound() throws Exception {
        mockMvc.perform(delete("/api/v1/instructor/courses/{courseId}/assignments/{assignmentId}",
                        testCourse.getCourseId(), 999L)
                        .with(mockInstructor(INSTRUCTOR_UID)))
                .andExpect(status().isNotFound());
    }
}
