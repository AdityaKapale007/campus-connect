package com.campusconnect.repository;

import com.campusconnect.entity.Faculty;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface FacultyRepository extends JpaRepository<Faculty, Long> {
    Optional<Faculty> findByUserId(Long userId);
    boolean existsByEmployeeIdIgnoreCase(String employeeId);
    List<Faculty> findByDepartmentId(Long departmentId);

    @Query("SELECT f FROM Faculty f WHERE (:deptId IS NULL OR f.department.id = :deptId) " +
           "AND (:q IS NULL OR LOWER(f.user.fullName) LIKE LOWER(CONCAT('%',:q,'%')) " +
           "OR LOWER(f.employeeId) LIKE LOWER(CONCAT('%',:q,'%')) " +
           "OR LOWER(f.user.email) LIKE LOWER(CONCAT('%',:q,'%')))")
    Page<Faculty> search(@Param("deptId") Long deptId, @Param("q") String q, Pageable pageable);
}
