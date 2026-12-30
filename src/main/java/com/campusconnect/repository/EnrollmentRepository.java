package com.campusconnect.repository;

import com.campusconnect.entity.Enrollment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {
    List<Enrollment> findByStudentIdAndActiveTrue(Long studentId);
    List<Enrollment> findBySubjectIdAndActiveTrue(Long subjectId);
    Optional<Enrollment> findByStudentIdAndSubjectId(Long studentId, Long subjectId);
    boolean existsByStudentIdAndSubjectIdAndActiveTrue(Long studentId, Long subjectId);
    long countBySubjectIdAndActiveTrue(Long subjectId);
}
