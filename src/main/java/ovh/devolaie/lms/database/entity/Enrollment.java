package ovh.devolaie.lms.database.entity;

import jakarta.persistence.*;
import lombok.*;
import ovh.devolaie.lms.database.data.EnrollmentId;

@Entity
@Table(name = "enrollment")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@IdClass(EnrollmentId.class)
public class Enrollment {
    @Id
    @Column(name = "course_id")
    private Long courseId;

    @Id
    @Column(name = "user_uid")
    private String userUid;
}
