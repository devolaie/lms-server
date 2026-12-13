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
public class SubmissionResponse {
    private Long submissionId;
    private Long assignmentId;
    private String userUid;
    private String firstName;
    private String lastName;
    private Integer marks;
    private LocalDateTime submittedAt;
    private boolean graded;

    public static SubmissionResponse from(Submission submission, String firstName, String lastName) {
        return SubmissionResponse.builder()
                .submissionId(submission.getSubmissionId())
                .assignmentId(submission.getAssignmentId())
                .userUid(submission.getUserUid())
                .firstName(firstName)
                .lastName(lastName)
                .marks(submission.getMarks())
                .submittedAt(submission.getSubmittedAt())
                .graded(submission.getMarks() != null)
                .build();
    }
}
