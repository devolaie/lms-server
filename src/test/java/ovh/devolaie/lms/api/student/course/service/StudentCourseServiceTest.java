package ovh.devolaie.lms.api.student.course.service;

import com.google.firebase.auth.FirebaseAuth;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import ovh.devolaie.lms.database.data.EnrollmentId;
import ovh.devolaie.lms.database.dto.request.CourseSearchRequest;
import ovh.devolaie.lms.database.dto.request.EnrollCourseRequest;
import ovh.devolaie.lms.database.dto.response.EnrollmentResponse;
import ovh.devolaie.lms.database.dto.response.StudentCourseDetailResponse;
import ovh.devolaie.lms.database.dto.response.StudentCourseResponse;
import ovh.devolaie.lms.database.entity.Assignment;
import ovh.devolaie.lms.database.entity.Course;
import ovh.devolaie.lms.database.entity.Enrollment;
import ovh.devolaie.lms.database.entity.User;
import ovh.devolaie.lms.database.repository.*;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class StudentCourseServiceTest {
    @Mock
    private FirebaseAuth firebaseAuth;

    @Mock
    private CourseRepository courseRepository;

    @Mock
    private EnrollmentRepository enrollmentRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private AssignmentRepository assignmentRepository;

    @Mock
    private SubmissionRepository submissionRepository;

    @InjectMocks
    private StudentCourseService studentCourseService;

    private String studentUid;
    private String instructorUid;
    private Long courseId;
    private Course mockCourse;
    private User mockInstructor;
    private User mockStudent;

    @BeforeEach
    void setup() {
        studentUid = "student-uid-123";
        instructorUid = "instructor-uid-456";
        courseId = 1L;

        mockInstructor = User.builder()
                .uid(instructorUid)
                .firstName("John")
                .lastName("Teacher")
                .build();

        mockStudent = User.builder()
                .uid(studentUid)
                .firstName("Jane")
                .lastName("Student")
                .build();

        mockCourse = Course.builder()
                .courseId(courseId)
                .instructorUid(instructorUid)
                .name("Test Course")
                .description("Course Description")
                .passcode("abc123")
                .build();
    }

    @Test
    void getAllCourses_ReturnsPagedCourses() {
        Pageable pageable = PageRequest.of(0, 20);
        Page<Course> coursePage = new PageImpl<>(List.of(mockCourse), pageable, 1);

        when(courseRepository.findAll(pageable)).thenReturn(coursePage);
        when(userRepository.findByUid(instructorUid)).thenReturn(Optional.of(mockInstructor));
        when(enrollmentRepository.countByCourseId(courseId)).thenReturn(5);
        when(enrollmentRepository.existsByCourseIdAndUserUid(courseId, studentUid))
                .thenReturn(false);

        Page<StudentCourseResponse> result = studentCourseService.getAllCourses(studentUid, pageable);

        assertThat(result.getContent()).hasSize(1);
        StudentCourseResponse response = result.getContent().get(0);
        assertThat(response.getCourseId()).isEqualTo(courseId);
        assertThat(response.getName()).isEqualTo("Test Course");
        assertThat(response.getInstructorName()).isEqualTo("John Teacher");
        assertThat(response.getEnrolledCount()).isEqualTo(5);
        assertThat(response.isEnrolled()).isFalse();
    }

    @Test
    void geTAllCourses_WhenStudentEnrolled_ShowsEnrollmentStatus() {
        Pageable pageable = PageRequest.of(0, 20);
        Page<Course> coursePage = new PageImpl<>(List.of(mockCourse), pageable, 1);

        when(courseRepository.findAll(pageable)).thenReturn(coursePage);
        when(userRepository.findByUid(instructorUid)).thenReturn(Optional.of(mockInstructor));
        when(enrollmentRepository.countByCourseId(courseId)).thenReturn(5);
        when(enrollmentRepository.existsByCourseIdAndUserUid(courseId, studentUid))
                .thenReturn(true);

        Page<StudentCourseResponse> result = studentCourseService.getAllCourses(studentUid, pageable);

        assertThat(result.getContent().get(0).isEnrolled()).isTrue();
    }

    @Test
    void searchCourses_ByName_ReturnsMatchingCourses() {
        CourseSearchRequest searchRequest = CourseSearchRequest.builder()
                .name("Test")
                .build();
        Pageable pageable = PageRequest.of(0, 20);
        Page<Course> coursePage = new PageImpl<>(List.of(mockCourse), pageable, 1);

        when(courseRepository.findByNameContainingIgnoreCase("Test", pageable))
                .thenReturn(coursePage);
        when(userRepository.findByUid(instructorUid)).thenReturn(Optional.of(mockInstructor));
        when(enrollmentRepository.countByCourseId(courseId)).thenReturn(5);
        when(enrollmentRepository.existsByCourseIdAndUserUid(courseId, studentUid))
                .thenReturn(false);

        Page<StudentCourseResponse> result = studentCourseService.searchCourses(
                studentUid, searchRequest, pageable);

        assertThat(result.getContent()).hasSize(1);
        verify(courseRepository).findByNameContainingIgnoreCase("Test", pageable);
    }

    @Test
    void searchCourses_ByInstructorName_ReturnsMatchingCourses() {
        CourseSearchRequest searchRequest = CourseSearchRequest.builder()
                .instructorName("Teacher")
                .build();
        Pageable pageable = PageRequest.of(0, 20);
        Page<Course> coursePage = new PageImpl<>(List.of(mockCourse), pageable, 1);

        when(courseRepository.findByInstructorNameContaining("Teacher", pageable))
                .thenReturn(coursePage);
        when(userRepository.findByUid(instructorUid)).thenReturn(Optional.of(mockInstructor));
        when(enrollmentRepository.countByCourseId(courseId)).thenReturn(5);
        when(enrollmentRepository.existsByCourseIdAndUserUid(courseId, studentUid))
                .thenReturn(false);

        Page<StudentCourseResponse> result = studentCourseService.searchCourses(
                studentUid, searchRequest, pageable);

        assertThat(result.getContent()).hasSize(1);
        verify(courseRepository).findByInstructorNameContaining("Teacher", pageable);
    }

    @Test
    void getCourseDetails_WhenEnrolled_ReturnsFullDetails() {
        when(courseRepository.findById(courseId)).thenReturn(Optional.of(mockCourse));
        when(enrollmentRepository.existsByCourseIdAndUserUid(courseId, studentUid))
                .thenReturn(true);
        when(userRepository.findByUid(instructorUid)).thenReturn(Optional.of(mockInstructor));
        when(enrollmentRepository.countByCourseId(courseId)).thenReturn(5);
        when(assignmentRepository.countByCourseId(courseId)).thenReturn(3);

        Assignment assignment1 = Assignment.builder().assignmentId(1L).build();
        Assignment assignment2 = Assignment.builder().assignmentId(2L).build();
        when(assignmentRepository.findByCourseId(courseId))
                .thenReturn(List.of(assignment1, assignment2));
        when(submissionRepository.existsByAssignmentIdAndUserUid(1L, studentUid))
                .thenReturn(true);
        when(submissionRepository.existsByAssignmentIdAndUserUid(2L, studentUid))
                .thenReturn(false);

        Optional<StudentCourseDetailResponse> result = studentCourseService
                .getCourseDetails(courseId, studentUid);

        assertThat(result).isPresent();
        StudentCourseDetailResponse response = result.get();
        assertThat(response.getCourseId()).isEqualTo(courseId);
        assertThat(response.getName()).isEqualTo("Test Course");
        assertThat(response.getInstructorName()).isEqualTo("John Teacher");
        assertThat(response.getEnrolledCount()).isEqualTo(5);
        assertThat(response.getAssignmentsCount()).isEqualTo(3);
        assertThat(response.getCompletedAssignments()).isEqualTo(1);
        assertThat(response.isEnrolled()).isTrue();
    }

    @Test
    void getCourseDetails_WhenNotEnrolled_ReturnsDetailsWithZeroCompletion() {
        when(courseRepository.findById(courseId)).thenReturn(Optional.of(mockCourse));
        when(enrollmentRepository.existsByCourseIdAndUserUid(courseId, studentUid))
                .thenReturn(false);
        when(userRepository.findByUid(instructorUid)).thenReturn(Optional.of(mockInstructor));
        when(enrollmentRepository.countByCourseId(courseId)).thenReturn(5);
        when(assignmentRepository.countByCourseId(courseId)).thenReturn(3);

        Optional<StudentCourseDetailResponse> result = studentCourseService
                .getCourseDetails(courseId, studentUid);

        assertThat(result).isPresent();
        assertThat(result.get().isEnrolled()).isFalse();
        assertThat(result.get().getCompletedAssignments()).isEqualTo(0);
        verify(assignmentRepository, never()).findByCourseId(any());
    }

    @Test
    void getCourseDetails_WhenCourseNotFound_ReturnsEmpty() {
        when(courseRepository.findById(courseId)).thenReturn(Optional.empty());

        Optional<StudentCourseDetailResponse> result = studentCourseService
                .getCourseDetails(courseId, studentUid);

        assertThat(result).isEmpty();
    }

    @Test
    void enrollInCourse_WithValidPascode_Success() {
        EnrollCourseRequest request = EnrollCourseRequest.builder()
                .courseId(courseId)
                .passcode("abc123")
                .build();

        when(courseRepository.findById(courseId)).thenReturn(Optional.of(mockCourse));
        when(enrollmentRepository.existsByCourseIdAndUserUid(courseId, studentUid))
                .thenReturn(false);
        when(enrollmentRepository.save(any(Enrollment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Optional<EnrollmentResponse> result = studentCourseService
                .enrollInCourse(studentUid, request);

        assertThat(result).isPresent();
        assertThat(result.get().getCourseId()).isEqualTo(courseId);
        assertThat(result.get().getCourseName()).isEqualTo("Test Course");

        verify(enrollmentRepository).save(argThat(enrollment ->
                enrollment.getCourseId().equals(courseId) &&
                        enrollment.getUserUid().equals(studentUid)));
    }

    @Test
    void enrollInCourse_WithInvalidPasscode_ReturnsEmpty() {
        EnrollCourseRequest request = EnrollCourseRequest.builder()
                .courseId(courseId)
                .passcode("wrong-passcode")
                .build();

        when(courseRepository.findById(courseId)).thenReturn(Optional.of(mockCourse));
        when(enrollmentRepository.existsByCourseIdAndUserUid(courseId, studentUid))
                .thenReturn(false);

        Optional<EnrollmentResponse> result = studentCourseService
                .enrollInCourse(studentUid, request);

        assertThat(result).isEmpty();
        verify(enrollmentRepository, never()).save(any());
    }

    @Test
    void enrollInCourse_WhenAlreadyEnrolled_ReturnsEmpty() {
        EnrollCourseRequest request = EnrollCourseRequest.builder()
                .courseId(courseId)
                .passcode("abc123")
                .build();

        when(courseRepository.findById(courseId)).thenReturn(Optional.of(mockCourse));
        when(enrollmentRepository.existsByCourseIdAndUserUid(courseId, studentUid))
                .thenReturn(true);

        Optional<EnrollmentResponse> result = studentCourseService
                .enrollInCourse(studentUid, request);

        assertThat(result).isEmpty();
        verify(enrollmentRepository, never()).save(any());
    }

    @Test
    void enrollInCourse_WithNoPasscode_AllowsEnrollment() {
        mockCourse.setPasscode(null);
        EnrollCourseRequest request = EnrollCourseRequest.builder()
                .courseId(courseId)
                .passcode("")
                .build();

        when(courseRepository.findById(courseId)).thenReturn(Optional.of(mockCourse));
        when(enrollmentRepository.existsByCourseIdAndUserUid(courseId, studentUid))
                .thenReturn(false);
        when(enrollmentRepository.save(any(Enrollment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Optional<EnrollmentResponse> result = studentCourseService
                .enrollInCourse(studentUid, request);

        assertThat(result).isPresent();
        verify(enrollmentRepository).save(any());
    }

    @Test
    void leaveCourse_WhenEnrolled_Success() {
        when(enrollmentRepository.existsByCourseIdAndUserUid(courseId, studentUid))
                .thenReturn(true);
        doNothing().when(enrollmentRepository).deleteById(any(EnrollmentId.class));

        boolean result = studentCourseService.leaveCourse(courseId, studentUid);

        assertThat(result).isTrue();
        verify(enrollmentRepository).deleteById(argThat(id ->
                id.getCourseId().equals(courseId) &&
                        id.getUserUid().equals(studentUid)));
    }

    @Test
    void leaveCourse_WhenNotEnrolled_ReturnsFalse() {
        when(enrollmentRepository.existsByCourseIdAndUserUid(courseId, studentUid))
                .thenReturn(false);

        boolean result = studentCourseService.leaveCourse(courseId, studentUid);

        assertThat(result).isFalse();
        verify(enrollmentRepository, never()).deleteById(any());
    }

    @Test
    void getEnrolledCourses_ReturnsAllEnrolledCourses() {
        Enrollment enrollment1 = Enrollment.builder()
                .courseId(1L).userUid(studentUid).build();
        Enrollment enrollment2 = Enrollment.builder()
                .courseId(2L).userUid(studentUid).build();

        Course course1 = Course.builder()
                .courseId(1L)
                .instructorUid(instructorUid)
                .name("Course 1")
                .build();
        Course course2 = Course.builder()
                .courseId(2L)
                .instructorUid(instructorUid)
                .name("Course 2")
                .build();

        when(enrollmentRepository.findByUserUid(studentUid))
                .thenReturn(List.of(enrollment1, enrollment2));
        when(courseRepository.findById(1L)).thenReturn(Optional.of(course1));
        when(courseRepository.findById(2L)).thenReturn(Optional.of(course2));
        when(userRepository.findByUid(instructorUid)).thenReturn(Optional.of(mockInstructor));
        when(enrollmentRepository.countByCourseId(any())).thenReturn(10);
        when(enrollmentRepository.existsByCourseIdAndUserUid(any(), eq(studentUid)))
                .thenReturn(true);

        List<StudentCourseResponse> result = studentCourseService.getEnrolledCourses(studentUid);

        assertThat(result).hasSize(2);
        assertThat(result.get(0).isEnrolled()).isTrue();
        assertThat(result.get(1).isEnrolled()).isTrue();
    }

    @Test
    void getEnrolledCourses_WhenNotEnrolledAnywhere_ReturnsEmptyList() {
        when(enrollmentRepository.findByUserUid(studentUid)).thenReturn(List.of());

        List<StudentCourseResponse> result = studentCourseService.getEnrolledCourses(studentUid);

        assertThat(result).isEmpty();
    }
}
