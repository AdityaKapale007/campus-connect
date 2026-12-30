package com.campusconnect.repository;

import com.campusconnect.entity.LostFoundItem;
import com.campusconnect.entity.enums.Enums.LostFoundStatus;
import com.campusconnect.entity.enums.Enums.LostFoundType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LostFoundItemRepository extends JpaRepository<LostFoundItem, Long> {
    @Query("SELECT l FROM LostFoundItem l WHERE (:type IS NULL OR l.type = :type) " +
           "AND (:status IS NULL OR l.status = :status) " +
           "AND (:q IS NULL OR LOWER(l.title) LIKE LOWER(CONCAT('%',:q,'%')) OR LOWER(l.description) LIKE LOWER(CONCAT('%',:q,'%')) OR LOWER(l.locationDescription) LIKE LOWER(CONCAT('%',:q,'%'))) " +
           "ORDER BY l.createdAt DESC")
    Page<LostFoundItem> search(@Param("type") LostFoundType type, @Param("status") LostFoundStatus status,
                               @Param("q") String q, Pageable pageable);
}
