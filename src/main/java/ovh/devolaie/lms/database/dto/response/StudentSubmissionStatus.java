package ovh.devolaie.lms.database.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentSubmissionStatus {
    private boolean submitted;
    private Long submissionId;
    private String submittedData;
    private Integer marks;
    private String validationResponse;
    private java.time.LocalDateTime submittedAt;
    private boolean graded;
}
