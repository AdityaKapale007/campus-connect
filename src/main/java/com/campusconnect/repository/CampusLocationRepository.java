package com.campusconnect.repository;

import com.campusconnect.entity.CampusLocation;
import com.campusconnect.entity.enums.Enums.LocationCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CampusLocationRepository extends JpaRepository<CampusLocation, Long> {
    List<CampusLocation> findByCategoryOrderByNameAsc(LocationCategory category);
    List<CampusLocation> findAllByOrderByCategoryAscNameAsc();
}
