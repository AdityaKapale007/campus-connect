package com.campusconnect.repository;

import com.campusconnect.entity.Announcement;
import com.campusconnect.entity.enums.Enums.AnnouncementCategory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AnnouncementRepository extends JpaRepository<Announcement, Long> {
    @Query("SELECT a FROM Announcement a WHERE (:category IS NULL OR a.category = :category) " +
           "AND (:deptId IS NULL OR a.department IS NULL OR a.department.id = :deptId) " +
           "AND (:q IS NULL OR LOWER(a.title) LIKE LOWER(CONCAT('%',:q,'%')) OR LOWER(a.content) LIKE LOWER(CONCAT('%',:q,'%'))) " +
           "ORDER BY a.pinned DESC, a.createdAt DESC")
    Page<Announcement> search(@Param("category") AnnouncementCategory category, @Param("deptId") Long deptId, @Param("q") String q, Pageable pageable);
}
