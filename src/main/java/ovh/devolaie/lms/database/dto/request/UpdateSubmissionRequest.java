package ovh.devolaie.lms.database.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpdateSubmissionRequest {
    @NotBlank(message = "Submitted data is required")
    private String submittedData;
}
