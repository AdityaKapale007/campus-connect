package com.campusconnect.repository;

import com.campusconnect.entity.Event;
import com.campusconnect.entity.enums.Enums.EventCategory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;

public interface EventRepository extends JpaRepository<Event, Long> {
    List<Event> findTop5ByActiveTrueAndEventDateAfterOrderByEventDateAsc(LocalDateTime now);

    @Query("SELECT e FROM Event e WHERE e.active = true AND (:category IS NULL OR e.category = :category) " +
           "AND (:q IS NULL OR LOWER(e.title) LIKE LOWER(CONCAT('%',:q,'%')) OR LOWER(e.venue) LIKE LOWER(CONCAT('%',:q,'%'))) " +
           "ORDER BY e.eventDate ASC")
    Page<Event> search(@Param("category") EventCategory category, @Param("q") String q, Pageable pageable);
}
