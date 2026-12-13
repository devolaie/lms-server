package ovh.devolaie.lms.api.instructor.course;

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
import ovh.devolaie.lms.database.dto.request.CreateCourseRequest;
import ovh.devolaie.lms.database.dto.request.UpdateCourseRequest;
import ovh.devolaie.lms.database.entity.Course;
import ovh.devolaie.lms.database.entity.Enrollment;
import ovh.devolaie.lms.database.entity.User;
import ovh.devolaie.lms.database.repository.CourseRepository;
import ovh.devolaie.lms.database.repository.EnrollmentRepository;
import ovh.devolaie.lms.database.repository.UserRepository;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static ovh.devolaie.lms.util.user.TestSecurityUtils.mockInstructor;

@SpringBootTest
@ActiveProfiles({"test", "courseTest"})
@TestPropertySource(
        locations = "classpath:application-test.properties"
)
@AutoConfigureMockMvc
public class CourseIntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private EnrollmentRepository enrollmentRepository;

    @Autowired
    private UserRepository userRepository;

    @MockitoBean
    private FirebaseAuth firebaseAuth;

    private static final String INSTRUCTOR_UID = "instructor-integration-test";
    private static final String OTHER_INSTRUCTOR_UID = "other-instructor-test";

    @BeforeEach
    void setup() {
        enrollmentRepository.deleteAll();
        courseRepository.deleteAll();
        userRepository.deleteAll();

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

    @AfterEach
    void teardown() {
        enrollmentRepository.deleteAll();
        courseRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void createCourse_WithValidData_SavesToDatabase() throws Exception {
        CreateCourseRequest request = CreateCourseRequest.builder()
                .name("Java Fundamentals")
                .description("Learn Java from scratch")
                .passcode("JAVA2024")
                .build();

        mockMvc.perform(post("/api/v1/instructor/courses")
                        .with(mockInstructor(INSTRUCTOR_UID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.courseId").exists())
                .andExpect(jsonPath("$.name").value("Java Fundamentals"))
                .andExpect(jsonPath("$.description").value("Learn Java from scratch"))
                .andExpect(jsonPath("$.passcode").value("JAVA2024"));

        List<Course> courses = courseRepository.findByInstructorUid(INSTRUCTOR_UID);
        assertThat(courses).hasSize(1);
        assertThat(courses.get(0).getName()).isEqualTo("Java Fundamentals");
    }

    @Test
    void createCourse_WithInvalidData_ReturnsBadRequest() throws Exception {
        CreateCourseRequest request = CreateCourseRequest.builder()
                .description("Test description")
                .build();

        mockMvc.perform(post("/api/v1/instructor/courses")
                        .with(mockInstructor(INSTRUCTOR_UID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        assertThat(courseRepository.count()).isZero();
    }

    @Test
    void getInstructorCourses_ReturnsOnlyOwnedCourses() throws Exception {
        Course course1 = Course.builder()
                .instructorUid(INSTRUCTOR_UID)
                .name("Java 101")
                .build();

        Course course2 = Course.builder()
                .instructorUid(INSTRUCTOR_UID)
                .name("Python 101")
                .build();

        Course otherCourse = Course.builder()
                .instructorUid(OTHER_INSTRUCTOR_UID)
                .name("C++ 101")
                .build();

        courseRepository.saveAll(List.of(course1, course2, otherCourse));

        mockMvc.perform(get("/api/v1/instructor/courses")
                        .with(mockInstructor(INSTRUCTOR_UID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[*].name", containsInAnyOrder("Java 101", "Python 101")));
    }

    @Test
    void getInstructorCourses_WhenNoCourses_ReturnsEmptyList() throws Exception {
        mockMvc.perform(get("/api/v1/instructor/courses")
                        .with(mockInstructor(INSTRUCTOR_UID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void getCourse_WhenOwned_ReturnsWithEnrollmentCounr() throws Exception {
        Course course = Course.builder()
                .instructorUid(INSTRUCTOR_UID)
                .name("Java 101")
                .description("Learn Java")
                .passcode("JAVA2024")
                .build();
        course = courseRepository.save(course);

        User user1 = userRepository.save(User.builder()
                .uid("student-1").firstName("John").lastName("Doe").build());
        User user2 = userRepository.save(User.builder()
                .uid("student-2").firstName("Jane").lastName("Smith").build());

        enrollmentRepository.saveAll(List.of(
                Enrollment.builder().courseId(course.getCourseId()).userUid(user1.getUid()).build(),
                Enrollment.builder().courseId(course.getCourseId()).userUid(user2.getUid()).build()
        ));

        mockMvc.perform(get("/api/v1/instructor/courses/" + course.getCourseId())
                        .with(mockInstructor(INSTRUCTOR_UID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.courseId").value(course.getCourseId()))
                .andExpect(jsonPath("$.name").value("Java 101"))
                .andExpect(jsonPath("$.enrolledCount").value(2));
    }

    @Test
    void getCourse_WhenNotOwned_ReturnsNotFound() throws Exception {
        Course course = Course.builder()
                .instructorUid(OTHER_INSTRUCTOR_UID)
                .name("Java 101")
                .build();
        course = courseRepository.save(course);

        mockMvc.perform(get("/api/v1/instructor/courses/" + course.getCourseId())
                        .with(mockInstructor(INSTRUCTOR_UID)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void getCourse_WhenDoesNotExist_ReturnsNotFound() throws Exception {
        mockMvc.perform(get("/api/v1/instructor/courses/999")
                        .with(mockInstructor(INSTRUCTOR_UID)))
                .andExpect(status().isNotFound());
    }

    @Test
    void updateCourse_WhenOwned_UpdatesInDatabase() throws Exception {
        Course course = Course.builder()
                .instructorUid(INSTRUCTOR_UID)
                .name("Original Name")
                .description("Original Description")
                .passcode("OLD123")
                .build();
        course = courseRepository.save(course);

        UpdateCourseRequest request = UpdateCourseRequest.builder()
                .name("Updated Name")
                .description("Updated Description")
                .passcode("NEW123")
                .build();

        mockMvc.perform(put("/api/v1/instructor/courses/" + course.getCourseId())
                        .with(mockInstructor(INSTRUCTOR_UID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated Name"))
                .andExpect(jsonPath("$.description").value("Updated Description"))
                .andExpect(jsonPath("$.passcode").value("NEW123"));

        Course updated = courseRepository.findById(course.getCourseId()).orElseThrow();
        assertThat(updated.getName()).isEqualTo("Updated Name");
        assertThat(updated.getDescription()).isEqualTo("Updated Description");
        assertThat(updated.getPasscode()).isEqualTo("NEW123");
    }

    @Test
    void updateCourse_WhenNotOwned_ReturnsNotFound() throws Exception {
        Course course = Course.builder()
                .instructorUid(OTHER_INSTRUCTOR_UID)
                .name("Java 101")
                .build();
        course = courseRepository.save(course);

        UpdateCourseRequest request = UpdateCourseRequest.builder()
                .name("Hacked Name")
                .build();

        mockMvc.perform(put("/api/v1/instructor/courses/" + course.getCourseId())
                        .with(mockInstructor(INSTRUCTOR_UID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());

        Course unchanged = courseRepository.findById(course.getCourseId()).orElseThrow();
        assertThat(unchanged.getName()).isEqualTo("Java 101");
    }

    @Test
    void deleteCourse_WhenOwned_RemovesFromDatabase() throws Exception {
        Course course = Course.builder()
                .instructorUid(INSTRUCTOR_UID)
                .name("Java 101")
                .build();
        course = courseRepository.save(course);

        Long courseId = course.getCourseId();

        mockMvc.perform(delete("/api/v1/instructor/courses/" + courseId)
                        .with(mockInstructor(INSTRUCTOR_UID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").exists());

        Optional<Course> deleted = courseRepository.findById(courseId);
        assertThat(deleted).isEmpty();
    }

    @Test
    void deleteCourse_AlsoDeletesEnrollments() throws Exception {
        Course course = Course.builder()
                .instructorUid(INSTRUCTOR_UID)
                .name("Java 101")
                .build();
        course = courseRepository.save(course);

        User user = userRepository.save(User.builder()
                .uid("student-1").firstName("John").lastName("Doe").build());

        Enrollment enrollment = Enrollment.builder()
                .courseId(course.getCourseId())
                .userUid(user.getUid())
                .build();
        enrollmentRepository.save(enrollment);

        mockMvc.perform(delete("/api/v1/instructor/courses/" + course.getCourseId())
                        .with(mockInstructor(INSTRUCTOR_UID)))
                .andExpect(status().isOk());

        List<Enrollment> remainingEnrollments = enrollmentRepository.findByCourseId(course.getCourseId());
        assertThat(remainingEnrollments).isEmpty();
    }

    @Test
    void deleteCourse_WhenNotOwned_ReturnsNotFound() throws Exception {
        Course course = Course.builder()
                .instructorUid(OTHER_INSTRUCTOR_UID)
                .name("Java 101")
                .build();
        course = courseRepository.save(course);

        Long courseId = course.getCourseId();

        mockMvc.perform(delete("/api/v1/instructor/courses/" + courseId)
                        .with(mockInstructor(INSTRUCTOR_UID)))
                .andExpect(status().isNotFound());

        Optional<Course> stillExists = courseRepository.findById(courseId);
        assertThat(stillExists).isPresent();
    }

    @Test
    void getEnrolledUsers_ReturnsUserDetails() throws Exception {
        Course course = Course.builder()
                .instructorUid(INSTRUCTOR_UID)
                .name("Java 101")
                .build();
        course = courseRepository.save(course);

        User user1 = userRepository.save(User.builder()
                .uid("student-1").firstName("John").lastName("Doe").build());
        User user2 = userRepository.save(User.builder()
                .uid("student-2").firstName("Jane").lastName("Smith").build());

        enrollmentRepository.saveAll(List.of(
                Enrollment.builder().courseId(course.getCourseId()).userUid(user1.getUid()).build(),
                Enrollment.builder().courseId(course.getCourseId()).userUid(user2.getUid()).build()
        ));

        mockMvc.perform(get("/api/v1/instructor/courses/" + course.getCourseId() + "/users")
                        .with(mockInstructor(INSTRUCTOR_UID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[*].firstName", containsInAnyOrder("John", "Jane")))
                .andExpect(jsonPath("$[*].lastName", containsInAnyOrder("Doe", "Smith")));
    }

    @Test
    void getEnrolledUsers_WhenNoEnrollments_ReturnsEmptyList() throws Exception {
        Course course = Course.builder()
                .instructorUid(INSTRUCTOR_UID)
                .name("Java 101")
                .build();
        course = courseRepository.save(course);

        mockMvc.perform(get("/api/v1/instructor/courses/" + course.getCourseId() + "/users")
                        .with(mockInstructor(INSTRUCTOR_UID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void getEnrolledUsers_WhenNotOwned_ReturnsEmptyList() throws Exception {
        Course course = Course.builder()
                .instructorUid(OTHER_INSTRUCTOR_UID)
                .name("Java 101")
                .build();
        course = courseRepository.save(course);

        mockMvc.perform(get("/api/v1/instructor/courses/" + course.getCourseId() + "/users")
                        .with(mockInstructor(INSTRUCTOR_UID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void kickStudent_WhenEnrolled_RemovesEnrollment() throws Exception {
        Course course = Course.builder()
                .instructorUid(INSTRUCTOR_UID)
                .name("Java 101")
                .build();
        course = courseRepository.save(course);

        User student = userRepository.save(User.builder()
                .uid("student-1").firstName("John").lastName("Doe").build());

        Enrollment enrollment = Enrollment.builder()
                .courseId(course.getCourseId())
                .userUid(student.getUid())
                .build();
        enrollmentRepository.save(enrollment);

        mockMvc.perform(delete("/api/v1/instructor/courses/" + course.getCourseId() + "/users/" + student.getUid())
                        .with(mockInstructor(INSTRUCTOR_UID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").exists())
                .andExpect(jsonPath("$.courseId").value(course.getCourseId()))
                .andExpect(jsonPath("$.userUid").value(student.getUid()));

        boolean stillEnrolled = enrollmentRepository.existsByCourseIdAndUserUid(
                course.getCourseId(), student.getUid());
        assertThat(stillEnrolled).isFalse();
    }

    @Test
    void kickStudent_WhenNotEnrolled_ReturnsNotFound() throws Exception {
        Course course = Course.builder()
                .instructorUid(INSTRUCTOR_UID)
                .name("Java 101")
                .build();
        course = courseRepository.save(course);

        User student = userRepository.save(User.builder()
                .uid("student-1").firstName("John").lastName("Doe").build());

        mockMvc.perform(delete("/api/v1/instructor/courses/" + course.getCourseId() + "/users/" + student.getUid())
                        .with(mockInstructor(INSTRUCTOR_UID)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void kickStudent_WhenNotOwned_ReturnsNotFound() throws Exception {
        Course course = Course.builder()
                .instructorUid(OTHER_INSTRUCTOR_UID)
                .name("Java 101")
                .build();
        course = courseRepository.save(course);

        User student = userRepository.save(User.builder()
                .uid("student-1").firstName("John").lastName("Doe").build());

        Enrollment enrollment = Enrollment.builder()
                .courseId(course.getCourseId())
                .userUid(student.getUid())
                .build();
        enrollmentRepository.save(enrollment);

        mockMvc.perform(delete("/api/v1/instructor/courses/" + course.getCourseId() + "/users/" + student.getUid())
                        .with(mockInstructor(INSTRUCTOR_UID)))
                .andExpect(status().isNotFound());

        boolean stillEnrolled = enrollmentRepository.existsByCourseIdAndUserUid(
                course.getCourseId(), student.getUid());
        assertThat(stillEnrolled).isTrue();
    }

    @Test
    void kickStudent_WhenCourseNotFound_ReturnsNotFound() throws Exception {
        User student = userRepository.save(User.builder()
                .uid("student-1").firstName("John").lastName("Doe").build());

        mockMvc.perform(delete("/api/v1/instructor/courses/999/users/" + student.getUid())
                        .with(mockInstructor(INSTRUCTOR_UID)))
                .andExpect(status().isNotFound());
    }
}
