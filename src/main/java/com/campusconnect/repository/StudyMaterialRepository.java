package com.campusconnect.repository;

import com.campusconnect.entity.StudyMaterial;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface StudyMaterialRepository extends JpaRepository<StudyMaterial, Long> {
    List<StudyMaterial> findByFacultyIdOrderByCreatedAtDesc(Long facultyId);

    @Query("SELECT m FROM StudyMaterial m WHERE (:subjectId IS NULL OR m.subject.id = :subjectId) " +
           "AND (:semester IS NULL OR m.semester = :semester) " +
           "AND (:q IS NULL OR LOWER(m.title) LIKE LOWER(CONCAT('%',:q,'%')) OR LOWER(m.subject.name) LIKE LOWER(CONCAT('%',:q,'%'))) " +
           "ORDER BY m.createdAt DESC")
    Page<StudyMaterial> search(@Param("subjectId") Long subjectId, @Param("semester") Integer semester, @Param("q") String q, Pageable pageable);
}
