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
public class AssignmentDetailResponse {
    private Long assignmentId;
    private Long courseId;
    private String courseName;
    private String name;
    private String description;
    private String inputData;
    private String outputData;
    private String sim;
    private Integer orderNum;
    private Integer submissionCount;

    public static AssignmentDetailResponse from(Assignment assignment, String courseName, int submissionCount) {
        return AssignmentDetailResponse.builder()
                .assignmentId(assignment.getAssignmentId())
                .courseId(assignment.getCourseId())
                .courseName(courseName)
                .name(assignment.getName())
                .description(assignment.getDescription())
                .inputData(assignment.getInputData())
                .outputData(assignment.getOutputData())
                .sim(assignment.getSim())
                .orderNum(assignment.getOrderNum())
                .submissionCount(submissionCount)
                .build();
    }
}
