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
public class CourseDetailResponse {
    private Long courseId;
    private String instructorUid;
    private String name;
    private String description;
    private String passcode;
    private Integer enrolledCount;

    public static CourseDetailResponse from(Course course, int enrolledCount) {
        return CourseDetailResponse.builder()
                .courseId(course.getCourseId())
                .instructorUid(course.getInstructorUid())
                .name(course.getName())
                .description(course.getDescription())
                .passcode(course.getPasscode())
                .enrolledCount(enrolledCount)
                .build();
    }
}
