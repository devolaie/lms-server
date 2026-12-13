package ovh.devolaie.lms.database.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import ovh.devolaie.lms.database.entity.Assignment;

import java.util.List;
import java.util.Optional;

@Repository
public interface AssignmentRepository extends JpaRepository<Assignment, Long> {
    List<Assignment> findByCourseId(Long courseId);

    List<Assignment> findByCourseIdOrderByOrderNum(Long courseId);

    @Query("SELECT a FROM Assignment a WHERE a.assignmentId = :assignmentId " +
            "AND EXISTS (SELECT 1 FROM Course c WHERE c.courseId = a.courseId " +
            "AND c.instructorUid = :instructorUid)")
    Optional<Assignment> findByAssignmentIdAndInstructorUid(
            @Param("assignmentId") Long assignmentId,
            @Param("instructorUid") String instructorUid
    );

    int countByCourseId(Long courseId);

    void deleteByCourseId(Long courseId);
}
