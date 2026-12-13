package ovh.devolaie.lms.database.data;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EnrollmentId implements Serializable {
    private Long courseId;
    private String userUid;
}
