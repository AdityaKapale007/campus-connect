package com.campusconnect.entity;

import com.campusconnect.entity.enums.Enums.LostFoundStatus;
import com.campusconnect.entity.enums.Enums.LostFoundType;
import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "lost_found_items", indexes = {
        @Index(name = "idx_lf_type_status", columnList = "type,status")
})
public class LostFoundItem extends BaseEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "reporter_id", nullable = false)
    private User reporter;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private LostFoundType type;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false, length = 60)
    private String category;

    @Column(name = "location_description", nullable = false, length = 200)
    private String locationDescription;

    @Column(name = "item_date", nullable = false)
    private LocalDate itemDate;

    @Column(name = "image_stored_name", length = 255)
    private String imageStoredName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private LostFoundStatus status = LostFoundStatus.OPEN;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public User getReporter() { return reporter; }
    public void setReporter(User reporter) { this.reporter = reporter; }
    public LostFoundType getType() { return type; }
    public void setType(LostFoundType type) { this.type = type; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getLocationDescription() { return locationDescription; }
    public void setLocationDescription(String locationDescription) { this.locationDescription = locationDescription; }
    public LocalDate getItemDate() { return itemDate; }
    public void setItemDate(LocalDate itemDate) { this.itemDate = itemDate; }
    public String getImageStoredName() { return imageStoredName; }
    public void setImageStoredName(String imageStoredName) { this.imageStoredName = imageStoredName; }
    public LostFoundStatus getStatus() { return status; }
    public void setStatus(LostFoundStatus status) { this.status = status; }
}
