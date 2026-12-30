package com.campusconnect.entity;

import com.campusconnect.entity.enums.Enums.LocationCategory;
import jakarta.persistence.*;

@Entity
@Table(name = "campus_locations")
public class CampusLocation extends BaseEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private LocationCategory category;

    @Column(length = 500)
    private String description;

    @Column(name = "building_code", length = 30)
    private String buildingCode;

    @Column(name = "floor_info", length = 80)
    private String floorInfo;

    @Column(nullable = false)
    private double latitude;

    @Column(nullable = false)
    private double longitude;

    @Column(name = "demo_location", nullable = false)
    private boolean demoLocation = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public LocationCategory getCategory() { return category; }
    public void setCategory(LocationCategory category) { this.category = category; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getBuildingCode() { return buildingCode; }
    public void setBuildingCode(String buildingCode) { this.buildingCode = buildingCode; }
    public String getFloorInfo() { return floorInfo; }
    public void setFloorInfo(String floorInfo) { this.floorInfo = floorInfo; }
    public double getLatitude() { return latitude; }
    public void setLatitude(double latitude) { this.latitude = latitude; }
    public double getLongitude() { return longitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }
    public boolean isDemoLocation() { return demoLocation; }
    public void setDemoLocation(boolean demoLocation) { this.demoLocation = demoLocation; }
}
