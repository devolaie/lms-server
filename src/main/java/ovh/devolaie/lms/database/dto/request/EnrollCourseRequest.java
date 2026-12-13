package ovh.devolaie.lms.database.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EnrollCourseRequest {
    @NotNull(message = "Course ID is required")
    private Long courseId;

    private String passcode;
}
