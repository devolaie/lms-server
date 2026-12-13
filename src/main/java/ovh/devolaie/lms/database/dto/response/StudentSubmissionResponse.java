package ovh.devolaie.lms.database.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ovh.devolaie.lms.database.entity.Submission;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentSubmissionResponse {
    private Long submissionId;
    private Long assignmentId;
    private String assignmentName;
    private String submittedData;
    private String validationResponse;
    private Integer marks;
    private LocalDateTime submittedAt;
    private boolean validated;
    private boolean graded;

    public static StudentSubmissionResponse from(
            Submission submission,
            String assignmentName) {
        return StudentSubmissionResponse.builder()
                .submissionId(submission.getSubmissionId())
                .assignmentId(submission.getAssignmentId())
                .assignmentName(assignmentName)
                .submittedData(submission.getSubmittedData())
                .validationResponse(submission.getValidationResponse())
                .marks(submission.getMarks())
                .submittedAt(submission.getSubmittedAt())
                .validated(submission.getValidationResponse() != null)
                .graded(submission.getMarks() != null)
                .build();
    }
}
