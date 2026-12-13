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
public class StudentCourseDetailResponse {
    private Long courseId;
    private String name;
    private String description;
    private String instructorName;
    private Integer enrolledCount;
    private Integer assignmentsCount;
    private Integer completedAssignments;

    @JsonProperty("isEnrolled")
    private boolean isEnrolled;

    public static StudentCourseDetailResponse from(
            Course course,
            String instructorName,
            int enrolledCount,
            int assignmentsCount,
            int completedAssignments,
            boolean isEnrolled) {
        return StudentCourseDetailResponse.builder()
                .courseId(course.getCourseId())
                .name(course.getName())
                .description(course.getDescription())
                .instructorName(instructorName)
                .enrolledCount(enrolledCount)
                .assignmentsCount(assignmentsCount)
                .completedAssignments(completedAssignments)
                .isEnrolled(isEnrolled)
                .build();
    }
}
