package com.campusconnect.repository;

import com.campusconnect.entity.Student;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Long> {
    Optional<Student> findByUserId(Long userId);
    Optional<Student> findByRollNumberIgnoreCase(String rollNumber);
    boolean existsByRollNumberIgnoreCase(String rollNumber);
    List<Student> findByClassGroupId(Long classId);
    List<Student> findByDepartmentId(Long departmentId);

    @Query("SELECT s FROM Student s WHERE (:deptId IS NULL OR s.department.id = :deptId) " +
           "AND (:classId IS NULL OR s.classGroup.id = :classId) " +
           "AND (:q IS NULL OR LOWER(s.user.fullName) LIKE LOWER(CONCAT('%',:q,'%')) " +
           "OR LOWER(s.rollNumber) LIKE LOWER(CONCAT('%',:q,'%')) " +
           "OR LOWER(s.user.email) LIKE LOWER(CONCAT('%',:q,'%')))")
    Page<Student> search(@Param("deptId") Long deptId, @Param("classId") Long classId, @Param("q") String q, Pageable pageable);
}
