package ovh.devolaie.lms.api.instructor.assignment.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.firebase.auth.FirebaseAuth;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ovh.devolaie.lms.api.instructor.assignment.service.AssignmentService;
import ovh.devolaie.lms.api.instructor.course.controller.CourseController;
import ovh.devolaie.lms.database.dto.request.CreateAssignmentRequest;
import ovh.devolaie.lms.database.dto.request.UpdateAssignmentRequest;
import ovh.devolaie.lms.database.dto.response.AssignmentResponse;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static ovh.devolaie.lms.util.user.TestSecurityUtils.mockInstructor;

@WebMvcTest(CourseController.class)
@ActiveProfiles({"test", "assignmentTest"})
public class AssignmentControllerTest {
    @MockitoBean
    private FirebaseAuth firebaseAuth;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AssignmentService assignmentService;

    private static final String INSTRUCTOR_UID = "instructor-123";
    private static final Long COURSE_ID = 1L;
    private static final Long ASSIGNMENT_ID = 10L;

    @Test
    void getAllAssignments_ReturnsListOfAssignments() throws Exception {
        List<AssignmentResponse> assignments = List.of(
                AssignmentResponse.builder()
                        .assignmentId(1L)
                        .courseId(COURSE_ID)
                        .name("Assignment 1")
                        .orderNum(1)
                        .build(),
                AssignmentResponse.builder()
                        .assignmentId(2L)
                        .courseId(COURSE_ID)
                        .name("Assignment 2")
                        .orderNum(2)
                        .build()
        );

        when(assignmentService.getAssignmentsForCourse(COURSE_ID, INSTRUCTOR_UID))
                .thenReturn(assignments);

        mockMvc.perform(get("/api/v1/instructor/courses/{courseId}/assignments", COURSE_ID)
                        .with(mockInstructor(INSTRUCTOR_UID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].name").value("Assignment 1"))
                .andExpect(jsonPath("$[1].name").value("Assignment 2"));

        verify(assignmentService).getAssignmentsForCourse(COURSE_ID, INSTRUCTOR_UID);
    }

    @Test
    void getAllAssignments_WhenNoAssignments_ReturnsEmptyList() throws Exception {
        when(assignmentService.getAssignmentsForCourse(COURSE_ID, INSTRUCTOR_UID))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/v1/instructor/courses/{courseId}/assignments", COURSE_ID)
                        .with(mockInstructor(INSTRUCTOR_UID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void getAssignment_WhenExists_ReturnsAssignment() throws Exception {
        AssignmentResponse response = AssignmentResponse.builder()
                .assignmentId(ASSIGNMENT_ID)
                .courseId(COURSE_ID)
                .name("Array Basics")
                .description("Learn arrays")
                .sim("array_sim")
                .orderNum(1)
                .build();

        when(assignmentService.getAssignment(ASSIGNMENT_ID, INSTRUCTOR_UID))
                .thenReturn(Optional.of(response));

        mockMvc.perform(get("/api/v1/instructor/courses/{courseId}/assignments/{assignmentId}",
                        COURSE_ID, ASSIGNMENT_ID)
                        .with(mockInstructor(INSTRUCTOR_UID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assignmentId").value(ASSIGNMENT_ID))
                .andExpect(jsonPath("$.name").value("Array Basics"))
                .andExpect(jsonPath("$.sim").value("array_sim"))
                .andExpect(jsonPath("$.orderNum").value(1))
                // Should NOT contain inputData/outputData
                .andExpect(jsonPath("$.inputData").doesNotExist())
                .andExpect(jsonPath("$.outputData").doesNotExist());
    }

    @Test
    void getAssignment_WhenNotFound_ReturnsNotFound() throws Exception {
        when(assignmentService.getAssignment(ASSIGNMENT_ID, INSTRUCTOR_UID))
                .thenReturn(Optional.empty());

        mockMvc.perform(get("/api/v1/instructor/courses/{courseId}/assignments/{assignmentId}",
                        COURSE_ID, ASSIGNMENT_ID)
                        .with(mockInstructor(INSTRUCTOR_UID)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void createAssignment_WithValidRequest_ReturnsCreated() throws Exception {
        CreateAssignmentRequest request = CreateAssignmentRequest.builder()
                .name("New Assignment")
                .description("Test description")
                .inputData("input.txt")
                .outputData("output.txt")
                .sim("test_sim")
                .orderNum(1)
                .build();

        AssignmentResponse response = AssignmentResponse.builder()
                .assignmentId(ASSIGNMENT_ID)
                .courseId(COURSE_ID)
                .name("New Assignment")
                .description("Test description")
                .build();

        when(assignmentService.createAssignment(eq(COURSE_ID), eq(INSTRUCTOR_UID), any()))
                .thenReturn(Optional.of(response));

        mockMvc.perform(post("/api/v1/instructor/courses/{courseId}/assignments", COURSE_ID)
                        .with(mockInstructor(INSTRUCTOR_UID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.assignmentId").value(ASSIGNMENT_ID))
                .andExpect(jsonPath("$.name").value("New Assignment"));

        verify(assignmentService).createAssignment(eq(COURSE_ID), eq(INSTRUCTOR_UID), any());
    }

    @Test
    void createAssignment_WithMissingName_ReturnsBadRequest() throws Exception {
        CreateAssignmentRequest request = CreateAssignmentRequest.builder()
                .description("Test description")
                .build();

        mockMvc.perform(post("/api/v1/instructor/courses/{courseId}/assignments", COURSE_ID)
                        .with(mockInstructor(INSTRUCTOR_UID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(assignmentService, never()).createAssignment(anyLong(), anyString(), any());
    }

    @Test
    void createAssignment_WhenCourseNotOwned_ReturnsNotFound() throws Exception {
        CreateAssignmentRequest request = CreateAssignmentRequest.builder()
                .name("New Assignment")
                .build();

        when(assignmentService.createAssignment(eq(COURSE_ID), eq(INSTRUCTOR_UID), any()))
                .thenReturn(Optional.empty());

        mockMvc.perform(post("/api/v1/instructor/courses/{courseId}/assignments", COURSE_ID)
                        .with(mockInstructor(INSTRUCTOR_UID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void updateAssignment_WithValidRequest_ReturnsUpdated() throws Exception {
        UpdateAssignmentRequest request = UpdateAssignmentRequest.builder()
                .name("Updated Assignment")
                .description("Updated description")
                .orderNum(2)
                .build();

        AssignmentResponse response = AssignmentResponse.builder()
                .assignmentId(ASSIGNMENT_ID)
                .courseId(COURSE_ID)
                .name("Updated Assignment")
                .description("Updated description")
                .sim("test_sim")
                .orderNum(2)
                .build();

        when(assignmentService.updateAssignment(eq(ASSIGNMENT_ID), eq(INSTRUCTOR_UID), any()))
                .thenReturn(Optional.of(response));

        mockMvc.perform(put("/api/v1/instructor/courses/{courseId}/assignments/{assignmentId}",
                        COURSE_ID, ASSIGNMENT_ID)
                        .with(mockInstructor(INSTRUCTOR_UID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated Assignment"))
                .andExpect(jsonPath("$.orderNum").value(2))
                .andExpect(jsonPath("$.inputData").doesNotExist())
                .andExpect(jsonPath("$.outputData").doesNotExist());

        verify(assignmentService).updateAssignment(eq(ASSIGNMENT_ID), eq(INSTRUCTOR_UID), any());
    }

    @Test
    void updateAssignment_WhenNotFound_ReturnsNotFound() throws Exception {
        UpdateAssignmentRequest request = UpdateAssignmentRequest.builder()
                .name("Updated Assignment")
                .build();

        when(assignmentService.updateAssignment(eq(ASSIGNMENT_ID), eq(INSTRUCTOR_UID), any()))
                .thenReturn(Optional.empty());

        mockMvc.perform(put("/api/v1/instructor/courses/{courseId}/assignments/{assignmentId}",
                        COURSE_ID, ASSIGNMENT_ID)
                        .with(mockInstructor(INSTRUCTOR_UID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void updateAssignment_WithInvalidData_ReturnsBadRequest() throws Exception {
        UpdateAssignmentRequest request = UpdateAssignmentRequest.builder()
                .name("")
                .build();

        mockMvc.perform(put("/api/v1/instructor/courses/{courseId}/assignments/{assignmentId}",
                        COURSE_ID, ASSIGNMENT_ID)
                        .with(mockInstructor(INSTRUCTOR_UID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(assignmentService, never()).updateAssignment(anyLong(), anyString(), any());
    }

    @Test
    void deleteAssignment_WhenExists_ReturnsOk() throws Exception {
        when(assignmentService.deleteAssignment(ASSIGNMENT_ID, INSTRUCTOR_UID))
                .thenReturn(true);

        mockMvc.perform(delete("/api/v1/instructor/courses/{courseId}/assignments/{assignmentId}",
                        COURSE_ID, ASSIGNMENT_ID)
                        .with(mockInstructor(INSTRUCTOR_UID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Assignment deleted successfully"));

        verify(assignmentService).deleteAssignment(ASSIGNMENT_ID, INSTRUCTOR_UID);
    }

    @Test
    void deleteAssignment_WhenNotFound_ReturnsNotFound() throws Exception {
        when(assignmentService.deleteAssignment(ASSIGNMENT_ID, INSTRUCTOR_UID))
                .thenReturn(false);

        mockMvc.perform(delete("/api/v1/instructor/courses/{courseId}/assignments/{assignmentId}",
                        COURSE_ID, ASSIGNMENT_ID)
                        .with(mockInstructor(INSTRUCTOR_UID)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").exists());
    }
}
