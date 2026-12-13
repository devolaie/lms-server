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
public class SubmissionDetailResponse {
    private Long submissionId;
    private Long assignmentId;
    private String assignmentName;
    private String userUid;
    private String firstName;
    private String lastName;
    private String submittedData;
    private Integer marks;
    private LocalDateTime submittedAt;
    private String validationResponse;
    private boolean graded;

    public static SubmissionDetailResponse from(
            Submission submission,
            String assignmentName,
            String firstName,
            String lastName) {
        return SubmissionDetailResponse.builder()
                .submissionId(submission.getSubmissionId())
                .assignmentId(submission.getAssignmentId())
                .assignmentName(assignmentName)
                .userUid(submission.getUserUid())
                .firstName(firstName)
                .lastName(lastName)
                .submittedData(submission.getSubmittedData())
                .marks(submission.getMarks())
                .submittedAt(submission.getSubmittedAt())
                .validationResponse(submission.getValidationResponse())
                .graded(submission.getMarks() != null)
                .build();
    }
}
