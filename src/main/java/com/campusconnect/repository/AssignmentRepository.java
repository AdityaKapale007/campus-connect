package com.campusconnect.repository;

import com.campusconnect.entity.Assignment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface AssignmentRepository extends JpaRepository<Assignment, Long> {
    List<Assignment> findByFacultyIdOrderByDueDateAsc(Long facultyId);
    List<Assignment> findBySubjectIdInOrderByDueDateAsc(List<Long> subjectIds);

    @Query("SELECT a FROM Assignment a WHERE (:subjectId IS NULL OR a.subject.id = :subjectId) " +
           "AND (:facultyId IS NULL OR a.faculty.id = :facultyId) " +
           "AND (:q IS NULL OR LOWER(a.title) LIKE LOWER(CONCAT('%',:q,'%'))) " +
           "ORDER BY a.dueDate ASC")
    Page<Assignment> search(@Param("subjectId") Long subjectId, @Param("facultyId") Long facultyId, @Param("q") String q, Pageable pageable);
}
