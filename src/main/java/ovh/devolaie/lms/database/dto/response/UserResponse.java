package ovh.devolaie.lms.database.dto.response;

import com.google.firebase.auth.UserRecord;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ovh.devolaie.lms.database.entity.User;

import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserResponse {
    private String uid;
    private String email;
    private String firstName;
    private String lastName;
    private List<String> roles;

    public static UserResponse from(UserRecord userRecord, User user) {
        List<String> roles = extractRoles(userRecord.getCustomClaims());

        return UserResponse.builder()
                .uid(userRecord.getUid())
                .email(userRecord.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .roles(roles)
                .build();
    }

    private static List<String> extractRoles(Map<String, Object> claims) {
        if (claims == null || !claims.containsKey("roles")) {
            return List.of();
        }

        Object claimsObj = claims.get("roles");
        return claimsObj instanceof List ? (List<String>) claimsObj : List.of();
    }
}
