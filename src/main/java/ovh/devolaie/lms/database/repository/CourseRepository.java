package ovh.devolaie.lms.database.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import ovh.devolaie.lms.database.entity.Course;

import java.util.List;
import java.util.Optional;

@Repository
public interface CourseRepository extends JpaRepository<Course, Long> {
    List<Course> findByInstructorUid(String instructorUid);

    Optional<Course> findByCourseIdAndInstructorUid(Long courseId, String instructorUid);

    boolean existsByCourseIdAndInstructorUid(Long courseId, String instructorUid);

    Page<Course> findByNameContainingIgnoreCase(String name, Pageable pageable);

    @Query("SELECT c FROM Course c " +
            "JOIN User u ON c.instructorUid = u.uid " +
            "WHERE LOWER(CONCAT(u.firstName, ' ', u.lastName)) LIKE LOWER(CONCAT('%', :instructorName, '%'))")
    Page<Course> findByInstructorNameContaining(
            @Param("instructorName") String instructorName,
            Pageable pageable);
}
