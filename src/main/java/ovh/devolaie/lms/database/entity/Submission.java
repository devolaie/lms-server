package ovh.devolaie.lms.database.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "submission")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Submission {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "submission_id")
    private Long submissionId;

    @Column(name = "assignment_id", nullable = false)
    private Long assignmentId;

    @Column(name = "user_uid", nullable = false)
    private String userUid;

    @Column(name = "submitted_data")
    private String submittedData;

    @Column(name = "marks")
    private Integer marks;

    @Column(name = "submitted_at")
    private LocalDateTime submittedAt;

    @Column(name = "validation_response")
    private String validationResponse;

    @PrePersist
    protected void onCreate() {
        if (submittedAt == null) {
            submittedAt = LocalDateTime.now();
        }
    }
}
