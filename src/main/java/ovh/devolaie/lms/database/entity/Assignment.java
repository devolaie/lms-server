package ovh.devolaie.lms.database.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "assignment")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Assignment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "assignment_id")
    private Long assignmentId;

    @Column(name = "course_id", nullable = false)
    private Long courseId;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "description")
    private String description;

    @Column(name = "input_data")
    private String inputData;

    @Column(name = "output_data")
    private String outputData;

    @Column(name = "sim")
    private String sim;

    @Column(name = "order_num")
    private Integer orderNum;
}
