package ovh.devolaie.lms.database.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SubmissionStatsResponse {
    private Long assignmentId;
    private Integer totalSubmissions;
    private Integer gradedSubmissions;
    private Integer ungradedSubmissions;
    private Double averageMarks;
}
