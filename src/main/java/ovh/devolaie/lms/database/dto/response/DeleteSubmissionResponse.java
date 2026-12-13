package ovh.devolaie.lms.database.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DeleteSubmissionResponse {
    private String message;
    private Long assignmentId;

    public static DeleteSubmissionResponse success(Long assignmentId) {
        return DeleteSubmissionResponse.builder()
                .message("Submission deleted successfully")
                .assignmentId(assignmentId)
                .build();
    }
}
