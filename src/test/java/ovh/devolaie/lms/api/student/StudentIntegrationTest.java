package ovh.devolaie.lms.api.student;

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
import ovh.devolaie.lms.database.dto.request.CreateSubmissionRequest;
import ovh.devolaie.lms.database.dto.request.EnrollCourseRequest;
import ovh.devolaie.lms.database.dto.request.UpdateSubmissionRequest;
import ovh.devolaie.lms.database.entity.*;
import ovh.devolaie.lms.database.repository.*;
import ovh.devolaie.lms.grpc.service.GrpcService;
import ovh.devolaie.lms.grpc.service.ValidationResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static ovh.devolaie.lms.util.user.TestSecurityUtils.mockUser;

@SpringBootTest
@ActiveProfiles({"test", "studentAssignmentTest", "studentCourseTest", "studentSubmissionTest"})
@TestPropertySource(
        locations = "classpath:application-test.properties"
)
@AutoConfigureMockMvc
public class StudentIntegrationTest {
    @MockitoBean
    private FirebaseAuth firebaseAuth;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private EnrollmentRepository enrollmentRepository;

    @Autowired
    private AssignmentRepository assignmentRepository;

    @Autowired
    private SubmissionRepository submissionRepository;

    @Autowired
    private UserRepository userRepository;

    @MockitoBean
    private GrpcService grpcValidationService;

    private String studentUid;
    private String otherStudentUid;
    private String instructorUid;
    private User instructor;
    private User student;
    private User otherStudent;
    private Course course;

    @BeforeEach
    void setup() {
        studentUid = "student-test-uid";
        otherStudentUid = "otherStudentUid";
        instructorUid = "instructor-test-uid";

        instructor = User.builder()
                .uid(instructorUid)
                .firstName("John")
                .lastName("Teacher")
                .build();
        userRepository.save(instructor);

        student = User.builder()
                .uid(studentUid)
                .firstName("Jane")
                .lastName("Student")
                .build();
        userRepository.save(student);

        otherStudent = User.builder()
                .uid(otherStudentUid)
                .firstName("John")
                .lastName("Smith")
                .build();
        userRepository.save(otherStudent);

        course = Course.builder()
                .instructorUid(instructorUid)
                .name("Integration Test Course")
                .description("Test Description")
                .passcode("test123")
                .build();
        courseRepository.save(course);

        when(grpcValidationService.validate(any(), any(), any(), any()))
                .thenReturn(ValidationResult.success("All tests passed"));
    }

    @AfterEach
    void teardown() {
        assignmentRepository.deleteAll();
        courseRepository.deleteAll();
        userRepository.deleteAll();
        enrollmentRepository.deleteAll();
        submissionRepository.deleteAll();
    }

    @Test
    void completeEnrollment() throws Exception {
        mockMvc.perform(get("/api/v1/student/courses")
                        .with(mockUser(studentUid)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].courseId").value(course.getCourseId()))
                .andExpect(jsonPath("$.content[0].isEnrolled").value(false));

        EnrollCourseRequest enrollRequest = EnrollCourseRequest.builder()
                .courseId(course.getCourseId())
                .passcode("test123")
                .build();

        mockMvc.perform(post("/api/v1/student/courses/enroll")
                        .with(mockUser(studentUid))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(enrollRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.courseId").value(course.getCourseId()))
                .andExpect(jsonPath("$.message").value(containsString("Successfully enrolled")));

        assertThat(enrollmentRepository.existsByCourseIdAndUserUid(
                course.getCourseId(), studentUid)).isTrue();

        mockMvc.perform(get("/api/v1/student/courses/enrolled")
                        .with(mockUser(studentUid)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].courseId").value(course.getCourseId()))
                .andExpect(jsonPath("$[0].isEnrolled").value(true));

        mockMvc.perform(get("/api/v1/student/courses/" + course.getCourseId())
                        .with(mockUser(studentUid)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.courseId").value(course.getCourseId()))
                .andExpect(jsonPath("$.isEnrolled").value(true));

        mockMvc.perform(delete("/api/v1/student/courses/" + course.getCourseId() + "/leave")
                        .with(mockUser(studentUid)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value(containsString("Successfully left")));

        assertThat(enrollmentRepository.existsByCourseIdAndUserUid(
                course.getCourseId(), studentUid)).isFalse();
    }

    @Test
    void enrollInCourse_WithWrongPasscode_Fails() throws Exception {
        EnrollCourseRequest request = EnrollCourseRequest.builder()
                .courseId(course.getCourseId())
                .passcode("wrong-passcode")
                .build();

        mockMvc.perform(post("/api/v1/student/courses/enroll")
                        .with(mockUser(studentUid))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());

        assertThat(enrollmentRepository.existsByCourseIdAndUserUid(
                course.getCourseId(), studentUid)).isFalse();
    }

    @Test
    void viewAssignment_WhenEnrolled() throws Exception {
        Enrollment enrollment = Enrollment.builder()
                .courseId(course.getCourseId())
                .userUid(studentUid)
                .build();
        enrollmentRepository.save(enrollment);

        Assignment assignment1 = Assignment.builder()
                .courseId(course.getCourseId())
                .name("Assignment 1")
                .description("Description 1")
                .orderNum(1)
                .build();
        assignmentRepository.save(assignment1);

        Assignment assignment2 = Assignment.builder()
                .courseId(course.getCourseId())
                .name("Assignment 2")
                .description("Description 2")
                .orderNum(2)
                .build();
        assignmentRepository.save(assignment2);

        mockMvc.perform(get("/api/v1/student/courses/" + course.getCourseId() + "/assignments")
                        .with(mockUser(studentUid)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].name").value("Assignment 1"))
                .andExpect(jsonPath("$[0].hasSubmission").value(false))
                .andExpect(jsonPath("$[1].name").value("Assignment 2"));
    }

    @Test
    void viewAssignments_WhenNotEnrolled_ReturnsEmptyList() throws Exception {
        Assignment assignment = Assignment.builder()
                .courseId(course.getCourseId())
                .name("Assignment 1")
                .build();
        assignmentRepository.save(assignment);

        mockMvc.perform(get("/api/v1/student/courses/" + course.getCourseId() + "/assignments")
                        .with(mockUser(studentUid)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void viewAssignmentDetails_DoesNotIncludeSensitiveData() throws Exception {
        enrollmentRepository.save(Enrollment.builder()
                .courseId(course.getCourseId())
                .userUid(studentUid)
                .build());

        Assignment assignment = Assignment.builder()
                .courseId(course.getCourseId())
                .name("Test Assignment")
                .description("Public description")
                .inputData("SECRET_INPUT")
                .outputData("SECRET_OUTPUT")
                .sim("test-service")
                .orderNum(1)
                .build();
        assignmentRepository.save(assignment);

        mockMvc.perform(get("/api/v1/student/courses/" + course.getCourseId() +
                        "/assignments/" + assignment.getAssignmentId())
                        .with(mockUser(studentUid)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Test Assignment"))
                .andExpect(jsonPath("$.description").value("Public description"))
                .andExpect(jsonPath("$.sim").value("test-service"))
                .andExpect(jsonPath("$.inputData").doesNotExist())
                .andExpect(jsonPath("$.outputData").doesNotExist());
    }

    @Test
    void completeSubmission() throws Exception {
        enrollmentRepository.save(Enrollment.builder()
                .courseId(course.getCourseId())
                .userUid(studentUid)
                .build());

        Assignment assignment = Assignment.builder()
                .courseId(course.getCourseId())
                .name("Coding Assignment")
                .sim("cpu-validator")
                .inputData("test input")
                .outputData("expected output")
                .build();
        assignmentRepository.save(assignment);

        CreateSubmissionRequest submitRequest = CreateSubmissionRequest.builder()
                .assignmentId(assignment.getAssignmentId())
                .submittedData("def solution(): return 'hello'")
                .build();

        mockMvc.perform(post("/api/v1/student/submissions")
                        .with(mockUser(studentUid))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(submitRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.submissionId").exists())
                .andExpect(jsonPath("$.assignmentName").value("Coding Assignment"))
                .andExpect(jsonPath("$.validationResponse").value("All tests passed"))
                .andExpect(jsonPath("$.validated").value(true))
                .andExpect(jsonPath("$.graded").value(false));

        verify(grpcValidationService).validate(
                eq("cpu-validator"),
                eq("def solution(): return 'hello'"),
                eq("test input"),
                eq("expected output"));

        Submission saved = submissionRepository.findByAssignmentIdAndUserUid(
                assignment.getAssignmentId(), studentUid).orElseThrow();
        assertThat(saved.getSubmittedData()).isEqualTo("def solution(): return 'hello'");
        assertThat(saved.getValidationResponse()).isEqualTo("All tests passed");

        UpdateSubmissionRequest updateRequest = UpdateSubmissionRequest.builder()
                .submittedData("def solution(): return 'hello world'")
                .build();

        mockMvc.perform(put("/api/v1/student/submissions/" + saved.getSubmissionId())
                        .with(mockUser(studentUid))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.submittedData").value("def solution(): return 'hello world'"));

        Submission updated = submissionRepository.findById(saved.getSubmissionId()).orElseThrow();
        assertThat(updated.getSubmittedData()).isEqualTo("def solution(): return 'hello world'");

        mockMvc.perform(get("/api/v1/student/submissions/assignment/" + assignment.getAssignmentId())
                        .with(mockUser(studentUid)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.submissionId").value(saved.getSubmissionId()))
                .andExpect(jsonPath("$.submittedData").value("def solution(): return 'hello world'"));

        mockMvc.perform(delete("/api/v1/student/submissions/" + saved.getSubmissionId())
                        .with(mockUser(studentUid)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value(containsString("deleted successfully")));

        assertThat(submissionRepository.findById(saved.getSubmissionId())).isEmpty();
    }

    @Test
    void submitAssignment_WhenNotEnrolled_Fails() throws Exception {
        Assignment assignment = Assignment.builder()
                .courseId(course.getCourseId())
                .name("Assignment")
                .build();
        assignmentRepository.save(assignment);

        CreateSubmissionRequest request = CreateSubmissionRequest.builder()
                .assignmentId(assignment.getAssignmentId())
                .submittedData("solution")
                .build();

        mockMvc.perform(post("/api/v1/student/submissions")
                        .with(mockUser(studentUid))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        assertThat(submissionRepository.count()).isZero();
    }

    @Test
    void updateSubmission_ByDifferentStudent_Fails() throws Exception {
        enrollmentRepository.save(Enrollment.builder()
                .courseId(course.getCourseId())
                .userUid(studentUid)
                .build());

        Assignment assignment = Assignment.builder()
                .courseId(course.getCourseId())
                .name("Assignment")
                .build();
        assignmentRepository.save(assignment);

        Submission otherSubmission = Submission.builder()
                .assignmentId(assignment.getAssignmentId())
                .userUid(otherStudentUid)
                .submittedData("other's work")
                .build();
        submissionRepository.save(otherSubmission);

        UpdateSubmissionRequest request = UpdateSubmissionRequest.builder()
                .submittedData("hacked data")
                .build();

        mockMvc.perform(put("/api/v1/student/submissions/" + otherSubmission.getSubmissionId())
                        .with(mockUser(studentUid))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());

        Submission unchanged = submissionRepository.findById(
                otherSubmission.getSubmissionId()).orElseThrow();
        assertThat(unchanged.getSubmittedData()).isEqualTo("other's work");
    }

    @Test
    void searchCourses_ByName() throws Exception {
        Course course2 = Course.builder()
                .instructorUid(instructorUid)
                .name("Advanced Java")
                .description("Description")
                .build();
        courseRepository.save(course2);

        Course course3 = Course.builder()
                .instructorUid(instructorUid)
                .name("Python Basics")
                .description("Description")
                .build();
        courseRepository.save(course3);

        mockMvc.perform(get("/api/v1/student/courses/search")
                        .with(mockUser(studentUid))
                        .param("name", "Java"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].name").value("Advanced Java"));
    }
}
