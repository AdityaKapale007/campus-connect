package com.campusconnect.repository;

import com.campusconnect.entity.Subject;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface SubjectRepository extends JpaRepository<Subject, Long> {
    Optional<Subject> findByCodeIgnoreCase(String code);
    boolean existsByCodeIgnoreCase(String code);
    List<Subject> findByFacultyId(Long facultyId);
    List<Subject> findByDepartmentId(Long departmentId);
    List<Subject> findByClassGroupId(Long classId);
}
