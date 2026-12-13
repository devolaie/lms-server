package ovh.devolaie.lms.database.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ovh.devolaie.lms.database.entity.Course;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentCourseResponse {
    private Long courseId;
    private String name;
    private String description;
    private String instructorName;
    private Integer enrolledCount;

    @JsonProperty("isEnrolled")
    private boolean isEnrolled;

    public static StudentCourseResponse from(
            Course course,
            String instructorName,
            int enrolledCount,
            boolean isEnrolled) {
        return StudentCourseResponse.builder()
                .courseId(course.getCourseId())
                .name(course.getName())
                .description(course.getDescription())
                .instructorName(instructorName)
                .enrolledCount(enrolledCount)
                .isEnrolled(isEnrolled)
                .build();
    }
}
