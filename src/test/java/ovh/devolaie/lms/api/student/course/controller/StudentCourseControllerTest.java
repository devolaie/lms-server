package ovh.devolaie.lms.api.student.course.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.firebase.auth.FirebaseAuth;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ovh.devolaie.lms.api.student.course.service.StudentCourseService;
import ovh.devolaie.lms.database.dto.request.CourseSearchRequest;
import ovh.devolaie.lms.database.dto.request.EnrollCourseRequest;
import ovh.devolaie.lms.database.dto.response.EnrollmentResponse;
import ovh.devolaie.lms.database.dto.response.StudentCourseDetailResponse;
import ovh.devolaie.lms.database.dto.response.StudentCourseResponse;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static ovh.devolaie.lms.util.user.TestSecurityUtils.mockUser;


@ActiveProfiles({"test", "studentCourseTest"})
@WebMvcTest(StudentCourseController.class)
public class StudentCourseControllerTest {
    @MockitoBean
    private FirebaseAuth firebaseAuth;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private StudentCourseService studentCourseService;

    private static final String STUDENT_UID = "student-uid-123";

    @Test
    void getAllCourses_ReturnsPagedCourses() throws Exception {
        StudentCourseResponse course = StudentCourseResponse.builder()
                .courseId(1L)
                .name("Test Course")
                .description("Description")
                .instructorName("John Teacher")
                .enrolledCount(10)
                .isEnrolled(false)
                .build();

        Page<StudentCourseResponse> page = new PageImpl<>(
                List.of(course),
                PageRequest.of(0, 20),
                1
        );

        when(studentCourseService.getAllCourses(eq(STUDENT_UID), any(Pageable.class)))
                .thenReturn(page);

        mockMvc.perform(get("/api/v1/student/courses")
                        .with(mockUser(STUDENT_UID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].courseId").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Test Course"))
                .andExpect(jsonPath("$.content[0].instructorName").value("John Teacher"))
                .andExpect(jsonPath("$.pageNumber").value(0))
                .andExpect(jsonPath("$.pageSize").value(20))
                .andExpect(jsonPath("$.totalElements").value(1));

        verify(studentCourseService).getAllCourses(eq(STUDENT_UID), any(Pageable.class));
    }

    @Test
    void getAllCourses_WithPagination_UsesProvidedParameters() throws Exception {
        Page<StudentCourseResponse> emptyPage = new PageImpl<>(
                List.of(),
                PageRequest.of(2, 10),
                0
        );

        when(studentCourseService.getAllCourses(eq(STUDENT_UID), any(Pageable.class)))
                .thenReturn(emptyPage);

        mockMvc.perform(get("/api/v1/student/courses")
                        .with(mockUser(STUDENT_UID))
                        .param("page", "2")
                        .param("size", "10")
                        .param("sort", "name"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pageNumber").value(2))
                .andExpect(jsonPath("$.pageSize").value(10));

        verify(studentCourseService).getAllCourses(
                eq(STUDENT_UID),
                argThat(pageable ->
                        pageable.getPageNumber() == 2 &&
                                pageable.getPageSize() == 10));
    }

    @Test
    void getAllCourses_WithDefaultPagination() throws Exception {
        Page<StudentCourseResponse> page = new PageImpl<>(
                List.of(),
                PageRequest.of(0, 20),
                0
        );

        when(studentCourseService.getAllCourses(eq(STUDENT_UID), any(Pageable.class)))
                .thenReturn(page);

        mockMvc.perform(get("/api/v1/student/courses")
                        .with(mockUser(STUDENT_UID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pageNumber").value(0))
                .andExpect(jsonPath("$.pageSize").value(20));
    }

    @Test
    void searchCourses_ByName_ReturnsMatchingCourses() throws Exception {
        StudentCourseResponse course = StudentCourseResponse.builder()
                .courseId(1L)
                .name("Java Programming")
                .build();

        Page<StudentCourseResponse> page = new PageImpl<>(
                List.of(course),
                PageRequest.of(0, 20),
                1
        );

        when(studentCourseService.searchCourses(
                eq(STUDENT_UID),
                any(CourseSearchRequest.class),
                any(Pageable.class)))
                .thenReturn(page);

        mockMvc.perform(get("/api/v1/student/courses/search")
                        .with(mockUser(STUDENT_UID))
                        .param("name", "Java"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("Java Programming"));

        verify(studentCourseService).searchCourses(
                eq(STUDENT_UID),
                argThat(req -> "Java".equals(req.getName())),
                any(Pageable.class));
    }

    @Test
    void searchCourses_ByInstructorName_ReturnsMatchingCourses() throws Exception {
        Page<StudentCourseResponse> page = new PageImpl<>(
                List.of(),
                PageRequest.of(0, 20),
                0
        );

        when(studentCourseService.searchCourses(
                eq(STUDENT_UID),
                any(CourseSearchRequest.class),
                any(Pageable.class)))
                .thenReturn(page);

        mockMvc.perform(get("/api/v1/student/courses/search")
                        .with(mockUser(STUDENT_UID))
                        .param("instructorName", "Smith"))
                .andExpect(status().isOk());

        verify(studentCourseService).searchCourses(
                eq(STUDENT_UID),
                argThat(req -> "Smith".equals(req.getInstructorName())),
                any(Pageable.class));
    }

    @Test
    void searchCourses_WithoutCriteria_ReturnsAll() throws Exception {
        Page<StudentCourseResponse> page = new PageImpl<>(
                List.of(),
                PageRequest.of(0, 20),
                0
        );

        when(studentCourseService.searchCourses(
                eq(STUDENT_UID),
                any(CourseSearchRequest.class),
                any(Pageable.class)))
                .thenReturn(page);

        mockMvc.perform(get("/api/v1/student/courses/search")
                        .with(mockUser(STUDENT_UID)))
                .andExpect(status().isOk());

        verify(studentCourseService).searchCourses(
                eq(STUDENT_UID),
                any(CourseSearchRequest.class),
                any(Pageable.class));
    }

    @Test
    void getEnrolledCourses_ReturnsEnrolledCourses() throws Exception {
        StudentCourseResponse course1 = StudentCourseResponse.builder()
                .courseId(1L)
                .name("Course 1")
                .isEnrolled(true)
                .build();

        StudentCourseResponse course2 = StudentCourseResponse.builder()
                .courseId(2L)
                .name("Course 2")
                .isEnrolled(true)
                .build();

        when(studentCourseService.getEnrolledCourses(STUDENT_UID))
                .thenReturn(List.of(course1, course2));

        mockMvc.perform(get("/api/v1/student/courses/enrolled")
                        .with(mockUser(STUDENT_UID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].courseId").value(1))
                .andExpect(jsonPath("$[0].isEnrolled").value(true))
                .andExpect(jsonPath("$[1].courseId").value(2));

        verify(studentCourseService).getEnrolledCourses(STUDENT_UID);
    }

    @Test
    void getEnrolledCourses_WhenNoneEnrolled_ReturnsEmptyList() throws Exception {
        when(studentCourseService.getEnrolledCourses(STUDENT_UID))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/v1/student/courses/enrolled")
                        .with(mockUser(STUDENT_UID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void getCourseDetails_WhenExists_ReturnsDetails() throws Exception {
        StudentCourseDetailResponse details = StudentCourseDetailResponse.builder()
                .courseId(1L)
                .name("Test Course")
                .description("Description")
                .instructorName("John Teacher")
                .enrolledCount(15)
                .assignmentsCount(5)
                .completedAssignments(3)
                .isEnrolled(true)
                .build();

        when(studentCourseService.getCourseDetails(1L, STUDENT_UID))
                .thenReturn(Optional.of(details));

        mockMvc.perform(get("/api/v1/student/courses/1")
                        .with(mockUser(STUDENT_UID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.courseId").value(1))
                .andExpect(jsonPath("$.name").value("Test Course"))
                .andExpect(jsonPath("$.enrolledCount").value(15))
                .andExpect(jsonPath("$.assignmentsCount").value(5))
                .andExpect(jsonPath("$.completedAssignments").value(3))
                .andExpect(jsonPath("$.isEnrolled").value(true));

        verify(studentCourseService).getCourseDetails(1L, STUDENT_UID);
    }

    @Test
    void getCourseDetails_WhenNotFound_ReturnsNotFound() throws Exception {
        when(studentCourseService.getCourseDetails(999L, STUDENT_UID))
                .thenReturn(Optional.empty());

        mockMvc.perform(get("/api/v1/student/courses/999")
                        .with(mockUser(STUDENT_UID)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Course not found"));
    }

    @Test
    void enrollInCourse_WithValidPasscode_ReturnsCreated() throws Exception {
        EnrollCourseRequest request = EnrollCourseRequest.builder()
                .courseId(1L)
                .passcode("abc123")
                .build();

        EnrollmentResponse response = EnrollmentResponse.builder()
                .courseId(1L)
                .courseName("Test Course")
                .message("Successfully enrolled in course")
                .build();

        when(studentCourseService.enrollInCourse(STUDENT_UID, request))
                .thenReturn(Optional.of(response));

        mockMvc.perform(post("/api/v1/student/courses/enroll")
                        .with(mockUser(STUDENT_UID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.courseId").value(1))
                .andExpect(jsonPath("$.courseName").value("Test Course"))
                .andExpect(jsonPath("$.message").value("Successfully enrolled in course"));

        verify(studentCourseService).enrollInCourse(STUDENT_UID, request);
    }

    @Test
    void enrollInCourse_WithInvalidPasscode_ReturnsBadRequest() throws Exception {
        EnrollCourseRequest request = EnrollCourseRequest.builder()
                .courseId(1L)
                .passcode("wrong")
                .build();

        when(studentCourseService.enrollInCourse(STUDENT_UID, request))
                .thenReturn(Optional.empty());

        mockMvc.perform(post("/api/v1/student/courses/enroll")
                        .with(mockUser(STUDENT_UID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void enrollInCourse_WithMissingCourseId_ReturnsBadRequest() throws Exception {
        EnrollCourseRequest request = EnrollCourseRequest.builder()
                .passcode("abc123")
                .build();

        mockMvc.perform(post("/api/v1/student/courses/enroll")
                        .with(mockUser(STUDENT_UID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(studentCourseService, never()).enrollInCourse(any(), any());
    }

    @Test
    void leaveCourse_WhenEnrolled_ReturnsOk() throws Exception {
        when(studentCourseService.leaveCourse(1L, STUDENT_UID))
                .thenReturn(true);

        mockMvc.perform(delete("/api/v1/student/courses/1/leave")
                        .with(mockUser(STUDENT_UID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Successfully left course"));

        verify(studentCourseService).leaveCourse(1L, STUDENT_UID);
    }

    @Test
    void leaveCourse_WhenNotEnrolled_ReturnsBadRequest() throws Exception {
        when(studentCourseService.leaveCourse(1L, STUDENT_UID))
                .thenReturn(false);

        mockMvc.perform(delete("/api/v1/student/courses/1/leave")
                        .with(mockUser(STUDENT_UID)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Not enrolled in this course"));
    }
}
