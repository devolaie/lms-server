package ovh.devolaie.lms.database.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateSubmissionRequest {
    @NotNull(message = "Assignment ID is required")
    private Long assignmentId;

    @NotBlank(message = "Submitted data is required")
    private String submittedData;
}
