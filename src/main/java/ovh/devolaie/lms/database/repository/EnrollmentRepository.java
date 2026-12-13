package ovh.devolaie.lms.database.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import ovh.devolaie.lms.database.data.EnrollmentId;
import ovh.devolaie.lms.database.entity.Enrollment;

import java.util.List;

@Repository
public interface EnrollmentRepository
        extends JpaRepository<Enrollment, EnrollmentId> {
    List<Enrollment> findByCourseId(Long courseId);

    int countByCourseId(Long courseId);

    List<Enrollment> findByUserUid(String userUid);

    boolean existsByCourseIdAndUserUid(Long courseId, String userUid);

    void deleteByCourseId(Long courseId);
}
