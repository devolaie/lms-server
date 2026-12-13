package ovh.devolaie.lms.database.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateUserRequest {
    @NotBlank(message = "UID is required")
    private String uid;

    @Email(message = "Email must be valid")
    private String email;

    private String firstName;
    private String lastName;
    private List<String> roles;
}
