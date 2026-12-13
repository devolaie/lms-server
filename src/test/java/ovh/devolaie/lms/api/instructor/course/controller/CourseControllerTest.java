package ovh.devolaie.lms.api.instructor.course.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.firebase.auth.FirebaseAuth;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ovh.devolaie.lms.api.instructor.course.service.CourseService;
import ovh.devolaie.lms.database.dto.request.CreateCourseRequest;
import ovh.devolaie.lms.database.dto.request.UpdateCourseRequest;
import ovh.devolaie.lms.database.dto.response.CourseDetailResponse;
import ovh.devolaie.lms.database.dto.response.CourseResponse;
import ovh.devolaie.lms.database.dto.response.EnrolledUserResponse;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static ovh.devolaie.lms.util.user.TestSecurityUtils.mockInstructor;

@WebMvcTest(CourseController.class)
@ActiveProfiles({"test", "courseTest"})
public class CourseControllerTest {
    @MockitoBean
    private FirebaseAuth firebaseAuth;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private CourseService courseService;

    private static final String INSTRUCTOR_UID = "instructor-123";

    @Test
    void createCourse_WithValidRequest_ReturnsCreated() throws Exception {
        CreateCourseRequest request = CreateCourseRequest.builder()
                .name("Java 101")
                .description("Introduction to Java")
                .passcode("JAVA2024")
                .build();

        CourseResponse response = CourseResponse.builder()
                .courseId(1L)
                .name("Java 101")
                .description("Introduction to Java")
                .passcode("JAVA2024")
                .build();

        when(courseService.createCourse(any(CreateCourseRequest.class), eq(INSTRUCTOR_UID)))
                .thenReturn(response);

        mockMvc.perform(post("/api/v1/instructor/courses")
                        .with(mockInstructor(INSTRUCTOR_UID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.courseId").value(1))
                .andExpect(jsonPath("$.name").value("Java 101"))
                .andExpect(jsonPath("$.description").value("Introduction to Java"))
                .andExpect(jsonPath("$.passcode").value("JAVA2024"));

        verify(courseService).createCourse(any(CreateCourseRequest.class), eq(INSTRUCTOR_UID));
    }

    @Test
    void createCourse_WithMissingName_ReturnsBadRequest() throws Exception {
        CreateCourseRequest request = CreateCourseRequest.builder()
                .description("Test description")
                .build();

        mockMvc.perform(post("/api/v1/instructor/courses")
                        .with(mockInstructor(INSTRUCTOR_UID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(courseService, never()).createCourse(any(), any());
    }

    @Test
    void createCourse_WithEmptyName_ReturnsBadRequest() throws Exception {
        CreateCourseRequest request = CreateCourseRequest.builder()
                .name("")
                .description("Test description")
                .build();

        mockMvc.perform(post("/api/v1/instructor/courses")
                        .with(mockInstructor(INSTRUCTOR_UID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(courseService, never()).createCourse(any(), any());
    }

    @Test
    void createCourse_WhenServiceThrowsException_ReturnsInternalServerError() throws Exception {
        CreateCourseRequest request = CreateCourseRequest.builder()
                .name("Java 101")
                .build();

        when(courseService.createCourse(any(), any()))
                .thenThrow(new RuntimeException("Database error"));

        mockMvc.perform(post("/api/v1/instructor/courses")
                        .with(mockInstructor(INSTRUCTOR_UID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void getInstructorCourses_ReturnsListOfCourses() throws Exception {
        List<CourseResponse> courses = List.of(
                CourseResponse.builder().courseId(1L).name("Java 101").build(),
                CourseResponse.builder().courseId(2L).name("Python 101").build()
        );

        when(courseService.getInstructorCourses(INSTRUCTOR_UID)).thenReturn(courses);

        mockMvc.perform(get("/api/v1/instructor/courses")
                        .with(mockInstructor(INSTRUCTOR_UID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].name").value("Java 101"))
                .andExpect(jsonPath("$[1].name").value("Python 101"));

        verify(courseService).getInstructorCourses(INSTRUCTOR_UID);
    }

    @Test
    void getInstructorCourses_WhenNoCourses_ReturnsEmptyList() throws Exception {
        when(courseService.getInstructorCourses(INSTRUCTOR_UID)).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/instructor/courses")
                        .with(mockInstructor(INSTRUCTOR_UID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void getCourse_WhenCourseExists_ReturnsCourseDetail() throws Exception {
        CourseDetailResponse response = CourseDetailResponse.builder()
                .courseId(1L)
                .instructorUid(INSTRUCTOR_UID)
                .name("Java 101")
                .description("Learn Java")
                .passcode("JAVA2024")
                .enrolledCount(10)
                .build();

        when(courseService.getCourse(1L, INSTRUCTOR_UID))
                .thenReturn(Optional.of(response));

        mockMvc.perform(get("/api/v1/instructor/courses/1")
                        .with(mockInstructor(INSTRUCTOR_UID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.courseId").value(1))
                .andExpect(jsonPath("$.name").value("Java 101"))
                .andExpect(jsonPath("$.enrolledCount").value(10));
    }

    @Test
    void getCourse_WhenCourseNotFound_ReturnsNotFound() throws Exception {
        when(courseService.getCourse(999L, INSTRUCTOR_UID))
                .thenReturn(Optional.empty());

        mockMvc.perform(get("/api/v1/instructor/courses/999")
                        .with(mockInstructor(INSTRUCTOR_UID)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void getCourse_WhenNotOwned_ReturnsNotFound() throws Exception {
        when(courseService.getCourse(1L, INSTRUCTOR_UID))
                .thenReturn(Optional.empty());

        mockMvc.perform(get("/api/v1/instructor/courses/1")
                        .with(mockInstructor(INSTRUCTOR_UID)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Course not found or you don't have access"));
    }

    @Test
    void updateCourse_WithValidRequest_ReturnsUpdatedCourse() throws Exception {
        UpdateCourseRequest request = UpdateCourseRequest.builder()
                .name("Updated Course")
                .description("Updated description")
                .passcode("NEW2024")
                .build();

        CourseResponse response = CourseResponse.builder()
                .courseId(1L)
                .name("Updated Course")
                .description("Updated description")
                .passcode("NEW2024")
                .build();

        when(courseService.updateCourse(eq(1L), any(UpdateCourseRequest.class), eq(INSTRUCTOR_UID)))
                .thenReturn(Optional.of(response));

        mockMvc.perform(put("/api/v1/instructor/courses/1")
                        .with(mockInstructor(INSTRUCTOR_UID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated Course"))
                .andExpect(jsonPath("$.description").value("Updated description"));

        verify(courseService).updateCourse(eq(1L), any(UpdateCourseRequest.class), eq(INSTRUCTOR_UID));
    }

    @Test
    void updateCourse_WhenCourseNotFound_ReturnsNotFound() throws Exception {
        UpdateCourseRequest request = UpdateCourseRequest.builder()
                .name("Updated Course")
                .build();

        when(courseService.updateCourse(eq(999L), any(), eq(INSTRUCTOR_UID)))
                .thenReturn(Optional.empty());

        mockMvc.perform(put("/api/v1/instructor/courses/999")
                        .with(mockInstructor(INSTRUCTOR_UID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void updateCourse_WithInvalidData_ReturnsBadRequest() throws Exception {
        UpdateCourseRequest request = UpdateCourseRequest.builder()
                .name("")
                .build();

        mockMvc.perform(put("/api/v1/instructor/courses/1")
                        .with(mockInstructor(INSTRUCTOR_UID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(courseService, never()).updateCourse(anyLong(), any(), any());
    }

    @Test
    void deleteCourse_WhenCourseExists_ReturnsOk() throws Exception {
        when(courseService.deleteCourse(1L, INSTRUCTOR_UID)).thenReturn(true);

        mockMvc.perform(delete("/api/v1/instructor/courses/1")
                        .with(mockInstructor(INSTRUCTOR_UID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Course deleted successfully"));

        verify(courseService).deleteCourse(1L, INSTRUCTOR_UID);
    }

    @Test
    void deleteCourse_WhenCourseNotFound_ReturnsNotFound() throws Exception {
        when(courseService.deleteCourse(999L, INSTRUCTOR_UID)).thenReturn(false);

        mockMvc.perform(delete("/api/v1/instructor/courses/999")
                        .with(mockInstructor(INSTRUCTOR_UID)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Course not found or you don't have access"));
    }

    @Test
    void deleteCourse_WhenNotOwned_ReturnsNotFound() throws Exception {
        when(courseService.deleteCourse(1L, INSTRUCTOR_UID)).thenReturn(false);

        mockMvc.perform(delete("/api/v1/instructor/courses/1")
                        .with(mockInstructor(INSTRUCTOR_UID)))
                .andExpect(status().isNotFound());
    }

    @Test
    void getEnrolledUsers_ReturnsListOfUsers() throws Exception {
        List<EnrolledUserResponse> users = List.of(
                EnrolledUserResponse.builder()
                        .userUid("user-1")
                        .firstName("John")
                        .lastName("Doe")
                        .build(),
                EnrolledUserResponse.builder()
                        .userUid("user-2")
                        .firstName("Jane")
                        .lastName("Smith")
                        .build()
        );

        when(courseService.getEnrolledUsers(1L, INSTRUCTOR_UID)).thenReturn(users);

        mockMvc.perform(get("/api/v1/instructor/courses/1/users")
                        .with(mockInstructor(INSTRUCTOR_UID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].firstName").value("John"))
                .andExpect(jsonPath("$[1].firstName").value("Jane"));
    }

    @Test
    void getEnrolledUsers_WhenNoEnrollments_ReturnsEmptyList() throws Exception {
        when(courseService.getEnrolledUsers(1L, INSTRUCTOR_UID)).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/instructor/courses/1/users")
                        .with(mockInstructor(INSTRUCTOR_UID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void getEnrolledUsers_WhenCourseNotOwned_ReturnsEmptyList() throws Exception {
        when(courseService.getEnrolledUsers(1L, INSTRUCTOR_UID)).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/instructor/courses/1/users")
                        .with(mockInstructor(INSTRUCTOR_UID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void kickStudent_WhenEnrolled_ReturnsOk() throws Exception {
        String studentUid = "student-123";

        when(courseService.kickStudent(1L, studentUid, INSTRUCTOR_UID))
                .thenReturn(true);

        mockMvc.perform(delete("/api/v1/instructor/courses/1/users/" + studentUid)
                        .with(mockInstructor(INSTRUCTOR_UID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").exists())
                .andExpect(jsonPath("$.courseId").value(1))
                .andExpect(jsonPath("$.userUid").value(studentUid));

        verify(courseService).kickStudent(1L, studentUid, INSTRUCTOR_UID);
    }

    @Test
    void kickStudent_WhenNotEnrolled_ReturnsNotFound() throws Exception {
        String studentUid = "student-123";

        when(courseService.kickStudent(1L, studentUid, INSTRUCTOR_UID))
                .thenReturn(false);

        mockMvc.perform(delete("/api/v1/instructor/courses/1/users/" + studentUid)
                        .with(mockInstructor(INSTRUCTOR_UID)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void kickStudent_WhenCourseNotOwned_ReturnsNotFound() throws Exception {
        String studentUid = "student-123";

        when(courseService.kickStudent(1L, studentUid, INSTRUCTOR_UID))
                .thenReturn(false);

        mockMvc.perform(delete("/api/v1/instructor/courses/1/users/" + studentUid)
                        .with(mockInstructor(INSTRUCTOR_UID)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Course not found, you don't have access, or student not enrolled"));
    }

    @Test
    void kickStudent_WhenCourseNotFound_ReturnsNotFound() throws Exception {
        String studentUid = "student-123";

        when(courseService.kickStudent(999L, studentUid, INSTRUCTOR_UID))
                .thenReturn(false);

        mockMvc.perform(delete("/api/v1/instructor/courses/999/users/" + studentUid)
                        .with(mockInstructor(INSTRUCTOR_UID)))
                .andExpect(status().isNotFound());
    }
}
