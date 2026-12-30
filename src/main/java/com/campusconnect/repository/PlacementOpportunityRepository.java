package com.campusconnect.repository;

import com.campusconnect.entity.PlacementOpportunity;
import com.campusconnect.entity.enums.Enums.OpportunityType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PlacementOpportunityRepository extends JpaRepository<PlacementOpportunity, Long> {
    @Query("SELECT p FROM PlacementOpportunity p WHERE (:includeInactive = true OR p.active = true) " +
           "AND (:type IS NULL OR p.opportunityType = :type) " +
           "AND (:q IS NULL OR LOWER(p.companyName) LIKE LOWER(CONCAT('%',:q,'%')) OR LOWER(p.roleTitle) LIKE LOWER(CONCAT('%',:q,'%'))) " +
           "ORDER BY p.applicationDeadline ASC")
    Page<PlacementOpportunity> search(@Param("includeInactive") boolean includeInactive, @Param("type") OpportunityType type,
                                      @Param("q") String q, Pageable pageable);
}
