package ovh.devolaie.lms.database.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import ovh.devolaie.lms.database.entity.Submission;

import java.util.List;
import java.util.Optional;

@Repository
public interface SubmissionRepository extends JpaRepository<Submission, Long> {
    List<Submission> findByAssignmentId(Long assignmentId);

    Optional<Submission> findByAssignmentIdAndUserUid(Long assignmentId, String userUid);

    List<Submission> findByUserUid(String userUid);

    int countByAssignmentId(Long assignmentId);

    boolean existsByAssignmentIdAndUserUid(Long assignmentId, String userUid);

    void deleteByAssignmentId(Long assignmentId);

    @Query("SELECT s FROM Submission s " +
            "WHERE s.submissionId = :submissionId " +
            "AND EXISTS (SELECT 1 FROM Assignment a " +
            "JOIN Course c ON a.courseId = c.courseId " +
            "WHERE a.assignmentId = s.assignmentId " +
            "AND c.instructorUid = :instructorUid)")
    Optional<Submission> findBySubmissionIdAndInstructorUid(
            @Param("submissionId") Long submissionId,
            @Param("instructorUid") String instructorUid
    );
}
