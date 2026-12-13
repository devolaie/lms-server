package ovh.devolaie.lms.database.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ovh.devolaie.lms.database.entity.Assignment;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentAssignmentDetailResponse {
    private Long assignmentId;
    private Long courseId;
    private String courseName;
    private String name;
    private String description;
    private String sim;
    private Integer orderNum;
    private StudentSubmissionStatus submissionStatus;

    public static StudentAssignmentDetailResponse from(
            Assignment assignment,
            String courseName,
            StudentSubmissionStatus status) {
        return StudentAssignmentDetailResponse.builder()
                .assignmentId(assignment.getAssignmentId())
                .courseId(assignment.getCourseId())
                .courseName(courseName)
                .name(assignment.getName())
                .description(assignment.getDescription())
                .sim(assignment.getSim())
                .orderNum(assignment.getOrderNum())
                .submissionStatus(status)
                .build();
    }
}
