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
public class StudentAssignmentResponse {
    private Long assignmentId;
    private Long courseId;
    private String name;
    private String description;
    private String sim;
    private Integer orderNum;
    private boolean hasSubmission;
    private Integer marks;

    public static StudentAssignmentResponse from(
            Assignment assignment,
            boolean hasSubmission,
            Integer marks) {
        return StudentAssignmentResponse.builder()
                .assignmentId(assignment.getAssignmentId())
                .courseId(assignment.getCourseId())
                .name(assignment.getName())
                .description(assignment.getDescription())
                .sim(assignment.getSim())
                .orderNum(assignment.getOrderNum())
                .hasSubmission(hasSubmission)
                .marks(marks)
                .build();
    }
}
