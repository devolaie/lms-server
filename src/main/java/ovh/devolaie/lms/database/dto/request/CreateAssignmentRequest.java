package ovh.devolaie.lms.database.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateAssignmentRequest {
    @NotBlank(message = "Assignment name is required")
    @Size(max = 255, message = "Name must not exceed 255 characters")
    private String name;

    private String description;

    private String inputData;

    private String outputData;

    @Size(max = 255, message = "Sim must not exceed 255 characters")
    private String sim;

    private Integer orderNum;
}
