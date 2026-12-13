package ovh.devolaie.lms.database.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ovh.devolaie.lms.database.entity.Course;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EnrollmentResponse {
    private Long courseId;
    private String courseName;
    private String message;

    public static EnrollmentResponse success(Course course) {
        return EnrollmentResponse.builder()
                .courseId(course.getCourseId())
                .courseName(course.getName())
                .message("Successfully enrolled in course")
                .build();
    }
}
