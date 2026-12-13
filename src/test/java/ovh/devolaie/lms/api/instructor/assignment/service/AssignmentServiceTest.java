package ovh.devolaie.lms.api.instructor.assignment.service;

import com.google.firebase.auth.FirebaseAuth;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ovh.devolaie.lms.database.dto.request.CreateAssignmentRequest;
import ovh.devolaie.lms.database.dto.request.UpdateAssignmentRequest;
import ovh.devolaie.lms.database.dto.response.AssignmentResponse;
import ovh.devolaie.lms.database.entity.Assignment;
import ovh.devolaie.lms.database.repository.AssignmentRepository;
import ovh.devolaie.lms.database.repository.CourseRepository;
import ovh.devolaie.lms.database.repository.SubmissionRepository;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class AssignmentServiceTest {
    @Mock
    private FirebaseAuth firebaseAuth;

    @Mock
    private AssignmentRepository assignmentRepository;

    @Mock
    private CourseRepository courseRepository;

    @Mock
    private SubmissionRepository submissionRepository;

    @InjectMocks
    private AssignmentService assignmentService;

    private static final String INSTRUCTOR_UID = "instructor-123";
    private static final Long COURSE_ID = 1L;
    private static final Long ASSIGNMENT_ID = 10L;

    private Assignment mockAssignment;

    @BeforeEach
    void setup() {
        mockAssignment = Assignment.builder()
                .assignmentId(ASSIGNMENT_ID)
                .courseId(COURSE_ID)
                .name("Array Basics")
                .description("Learn about arrays")
                .inputData("input.txt")
                .outputData("output.txt")
                .sim("array_sim")
                .orderNum(1)
                .build();
    }

    @Test
    void getAssignmentsForCourse_WhenCourseOwned_ReturnsAssignment() {
        Assignment assignment1 = Assignment.builder()
                .assignmentId(1L)
                .courseId(COURSE_ID)
                .name("Assignment 1")
                .orderNum(1)
                .build();

        Assignment assignment2 = Assignment.builder()
                .assignmentId(2L)
                .courseId(COURSE_ID)
                .name("Assignment 2")
                .orderNum(2)
                .build();

        when(courseRepository.existsByCourseIdAndInstructorUid(COURSE_ID, INSTRUCTOR_UID))
                .thenReturn(true);
        when(assignmentRepository.findByCourseIdOrderByOrderNum(COURSE_ID))
                .thenReturn(List.of(assignment1, assignment2));

        List<AssignmentResponse> assignments =
                assignmentService.getAssignmentsForCourse(COURSE_ID, INSTRUCTOR_UID);

        assertThat(assignments).hasSize(2);
        assertThat(assignments).extracting(AssignmentResponse::getName)
                .containsExactly("Assignment 1", "Assignment 2");

        verify(courseRepository).existsByCourseIdAndInstructorUid(COURSE_ID, INSTRUCTOR_UID);
        verify(assignmentRepository).findByCourseIdOrderByOrderNum(COURSE_ID);
    }

    @Test
    void getAssignmentsForCourse_WhenCourseNotOwned_ReturnsEmptyList() {
        when(courseRepository.existsByCourseIdAndInstructorUid(COURSE_ID, INSTRUCTOR_UID))
                .thenReturn(false);

        List<AssignmentResponse> assignments =
                assignmentService.getAssignmentsForCourse(COURSE_ID, INSTRUCTOR_UID);

        assertThat(assignments).isEmpty();
        verify(assignmentRepository, never()).findByCourseIdOrderByOrderNum(any());
    }

    @Test
    void getAssignmentsForCourse_WhenNoAssignments_ReturnsEmptyList() {
        when(courseRepository.existsByCourseIdAndInstructorUid(COURSE_ID, INSTRUCTOR_UID))
                .thenReturn(true);
        when(assignmentRepository.findByCourseIdOrderByOrderNum(COURSE_ID))
                .thenReturn(List.of());

        List<AssignmentResponse> assignments =
                assignmentService.getAssignmentsForCourse(COURSE_ID, INSTRUCTOR_UID);

        assertThat(assignments).isEmpty();
    }

    @Test
    void getAssignment_WhenExists_ReturnsAssignment() {
        when(assignmentRepository.findByAssignmentIdAndInstructorUid(ASSIGNMENT_ID, INSTRUCTOR_UID))
                .thenReturn(Optional.of(mockAssignment));

        Optional<AssignmentResponse> response =
                assignmentService.getAssignment(ASSIGNMENT_ID, INSTRUCTOR_UID);

        assertThat(response).isPresent();
        assertThat(response.get().getAssignmentId()).isEqualTo(ASSIGNMENT_ID);
        assertThat(response.get().getName()).isEqualTo("Array Basics");
        assertThat(response.get().getOrderNum()).isEqualTo(1);
        assertThat(response.get()).hasFieldOrProperty("sim");
        assertThat(response.get()).doesNotHaveToString("inputData");
    }

    @Test
    void getAssignment_WhenNotFound_ReturnsEmpty() {
        when(assignmentRepository.findByAssignmentIdAndInstructorUid(ASSIGNMENT_ID, INSTRUCTOR_UID))
                .thenReturn(Optional.empty());

        Optional<AssignmentResponse> response =
                assignmentService.getAssignment(ASSIGNMENT_ID, INSTRUCTOR_UID);

        assertThat(response).isEmpty();
    }

    @Test
    void getAssignment_WhenWrongInstructor_ReturnsEmpty() {
        String wrongInstructor = "wrong-instructor";
        when(assignmentRepository.findByAssignmentIdAndInstructorUid(ASSIGNMENT_ID, wrongInstructor))
                .thenReturn(Optional.empty());

        Optional<AssignmentResponse> response =
                assignmentService.getAssignment(ASSIGNMENT_ID, wrongInstructor);

        assertThat(response).isEmpty();
    }

    @Test
    void createAssignment_WhenCourseOwned_Success() {
        CreateAssignmentRequest request = CreateAssignmentRequest.builder()
                .name("New Assignment")
                .description("Test description")
                .inputData("input.txt")
                .outputData("output.txt")
                .sim("test_sim")
                .orderNum(1)
                .build();

        when(courseRepository.existsByCourseIdAndInstructorUid(COURSE_ID, INSTRUCTOR_UID))
                .thenReturn(true);
        when(assignmentRepository.save(any(Assignment.class))).thenReturn(mockAssignment);

        Optional<AssignmentResponse> response =
                assignmentService.createAssignment(COURSE_ID, INSTRUCTOR_UID, request);

        assertThat(response).isPresent();
        assertThat(response.get().getName()).isEqualTo("Array Basics");

        verify(courseRepository).existsByCourseIdAndInstructorUid(COURSE_ID, INSTRUCTOR_UID);
        verify(assignmentRepository).save(argThat(assignment ->
                assignment.getCourseId().equals(COURSE_ID) &&
                        assignment.getName().equals("New Assignment")
        ));
    }

    @Test
    void createAssignment_WhenCourseNotOwned_ReturnsEmpty() {
        CreateAssignmentRequest request = CreateAssignmentRequest.builder()
                .name("New Assignment")
                .build();

        when(courseRepository.existsByCourseIdAndInstructorUid(COURSE_ID, INSTRUCTOR_UID))
                .thenReturn(false);

        Optional<AssignmentResponse> response =
                assignmentService.createAssignment(COURSE_ID, INSTRUCTOR_UID, request);

        assertThat(response).isEmpty();
        verify(assignmentRepository, never()).save(any());
    }

    @Test
    void createAssignment_WithNullOptionalFields_Success() {
        CreateAssignmentRequest request = CreateAssignmentRequest.builder()
                .name("Minimal Assignment")
                .description(null)
                .inputData(null)
                .outputData(null)
                .sim(null)
                .orderNum(null)
                .build();

        Assignment savedAssignment = Assignment.builder()
                .assignmentId(ASSIGNMENT_ID)
                .courseId(COURSE_ID)
                .name("Minimal Assignment")
                .description(null)
                .build();

        when(courseRepository.existsByCourseIdAndInstructorUid(COURSE_ID, INSTRUCTOR_UID))
                .thenReturn(true);
        when(assignmentRepository.save(any(Assignment.class))).thenReturn(savedAssignment);

        Optional<AssignmentResponse> response =
                assignmentService.createAssignment(COURSE_ID, INSTRUCTOR_UID, request);

        assertThat(response).isPresent();
        assertThat(response.get().getDescription()).isNull();
    }

    @Test
    void updateAssignment_WhenExists_Success() {
        UpdateAssignmentRequest request = UpdateAssignmentRequest.builder()
                .name("Updated Assignment")
                .description("Updated description")
                .inputData("new_input.txt")
                .outputData("new_output.txt")
                .sim("new_sim")
                .orderNum(2)
                .build();

        when(assignmentRepository.findByAssignmentIdAndInstructorUid(ASSIGNMENT_ID, INSTRUCTOR_UID))
                .thenReturn(Optional.of(mockAssignment));
        when(assignmentRepository.save(any(Assignment.class))).thenReturn(mockAssignment);

        Optional<AssignmentResponse> response =
                assignmentService.updateAssignment(ASSIGNMENT_ID, INSTRUCTOR_UID, request);

        assertThat(response).isPresent();
        assertThat(mockAssignment.getName()).isEqualTo("Updated Assignment");
        assertThat(mockAssignment.getDescription()).isEqualTo("Updated description");
        assertThat(mockAssignment.getOrderNum()).isEqualTo(2);

        verify(assignmentRepository).save(mockAssignment);
    }

    @Test
    void updateAssignment_WhenNotFound_ReturnsEmpty() {
        UpdateAssignmentRequest request = UpdateAssignmentRequest.builder()
                .name("Updated Assignment")
                .build();

        when(assignmentRepository.findByAssignmentIdAndInstructorUid(ASSIGNMENT_ID, INSTRUCTOR_UID))
                .thenReturn(Optional.empty());

        Optional<AssignmentResponse> response =
                assignmentService.updateAssignment(ASSIGNMENT_ID, INSTRUCTOR_UID, request);

        assertThat(response).isEmpty();
        verify(assignmentRepository, never()).save(any());
    }

    @Test
    void updateAssignment_WhenWrongInstructor_ReturnsEmpty() {
        UpdateAssignmentRequest request = UpdateAssignmentRequest.builder()
                .name("Updated Assignment")
                .build();

        String wrongInstructor = "wrong-instructor";
        when(assignmentRepository.findByAssignmentIdAndInstructorUid(ASSIGNMENT_ID, wrongInstructor))
                .thenReturn(Optional.empty());

        Optional<AssignmentResponse> response =
                assignmentService.updateAssignment(ASSIGNMENT_ID, wrongInstructor, request);

        assertThat(response).isEmpty();
    }

    @Test
    void deleteAssignment_WhenExists_Success() {
        when(assignmentRepository.findByAssignmentIdAndInstructorUid(ASSIGNMENT_ID, INSTRUCTOR_UID))
                .thenReturn(Optional.of(mockAssignment));

        boolean deleted = assignmentService.deleteAssignment(ASSIGNMENT_ID, INSTRUCTOR_UID);

        assertThat(deleted).isTrue();
        verify(assignmentRepository).delete(mockAssignment);
    }

    @Test
    void deleteAssignment_WhenNotFound_ReturnsFalse() {
        when(assignmentRepository.findByAssignmentIdAndInstructorUid(ASSIGNMENT_ID, INSTRUCTOR_UID))
                .thenReturn(Optional.empty());

        boolean deleted = assignmentService.deleteAssignment(ASSIGNMENT_ID, INSTRUCTOR_UID);

        assertThat(deleted).isFalse();
        verify(assignmentRepository, never()).delete(any());
    }

    @Test
    void deleteAssignment_WhenWrongInstructor_ReturnsFalse() {
        String wrongInstructor = "wrong-instructor";
        when(assignmentRepository.findByAssignmentIdAndInstructorUid(ASSIGNMENT_ID, wrongInstructor))
                .thenReturn(Optional.empty());

        boolean deleted = assignmentService.deleteAssignment(ASSIGNMENT_ID, wrongInstructor);

        assertThat(deleted).isFalse();
    }
}
