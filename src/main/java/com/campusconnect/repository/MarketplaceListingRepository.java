package com.campusconnect.repository;

import com.campusconnect.entity.MarketplaceListing;
import com.campusconnect.entity.enums.Enums.ListingCategory;
import com.campusconnect.entity.enums.Enums.ListingStatus;
import com.campusconnect.entity.enums.Enums.ListingType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MarketplaceListingRepository extends JpaRepository<MarketplaceListing, Long> {
    @Query("SELECT m FROM MarketplaceListing m WHERE (:includeRemoved = true OR m.status <> com.campusconnect.entity.enums.Enums$ListingStatus.REMOVED) " +
           "AND (:category IS NULL OR m.category = :category) " +
           "AND (:type IS NULL OR m.listingType = :type) " +
           "AND (:status IS NULL OR m.status = :status) " +
           "AND (:q IS NULL OR LOWER(m.title) LIKE LOWER(CONCAT('%',:q,'%')) OR LOWER(m.description) LIKE LOWER(CONCAT('%',:q,'%'))) " +
           "ORDER BY m.createdAt DESC")
    Page<MarketplaceListing> search(@Param("includeRemoved") boolean includeRemoved, @Param("category") ListingCategory category,
                                    @Param("type") ListingType type, @Param("status") ListingStatus status,
                                    @Param("q") String q, Pageable pageable);
}
