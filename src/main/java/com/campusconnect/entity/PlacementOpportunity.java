package com.campusconnect.entity;

import com.campusconnect.entity.enums.Enums.OpportunityType;
import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "placement_opportunities", indexes = {
        @Index(name = "idx_place_deadline", columnList = "application_deadline")
})
public class PlacementOpportunity extends BaseEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "company_name", nullable = false, length = 180)
    private String companyName;

    @Column(name = "role_title", nullable = false, length = 180)
    private String roleTitle;

    @Enumerated(EnumType.STRING)
    @Column(name = "opportunity_type", nullable = false, length = 25)
    private OpportunityType opportunityType;

    @Column(length = 150)
    private String location;

    @Column(length = 100)
    private String compensation;

    @Column(name = "eligibility_criteria", length = 500)
    private String eligibilityCriteria;

    @Column(name = "min_cgpa")
    private double minCgpa = 0.0;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "prep_resources", columnDefinition = "TEXT")
    private String prepResources;

    @Column(name = "application_deadline", nullable = false)
    private LocalDate applicationDeadline;

    @Column(nullable = false)
    private boolean active = true;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "posted_by_id", nullable = false)
    private User postedBy;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }
    public String getRoleTitle() { return roleTitle; }
    public void setRoleTitle(String roleTitle) { this.roleTitle = roleTitle; }
    public OpportunityType getOpportunityType() { return opportunityType; }
    public void setOpportunityType(OpportunityType opportunityType) { this.opportunityType = opportunityType; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public String getCompensation() { return compensation; }
    public void setCompensation(String compensation) { this.compensation = compensation; }
    public String getEligibilityCriteria() { return eligibilityCriteria; }
    public void setEligibilityCriteria(String eligibilityCriteria) { this.eligibilityCriteria = eligibilityCriteria; }
    public double getMinCgpa() { return minCgpa; }
    public void setMinCgpa(double minCgpa) { this.minCgpa = minCgpa; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getPrepResources() { return prepResources; }
    public void setPrepResources(String prepResources) { this.prepResources = prepResources; }
    public LocalDate getApplicationDeadline() { return applicationDeadline; }
    public void setApplicationDeadline(LocalDate applicationDeadline) { this.applicationDeadline = applicationDeadline; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public User getPostedBy() { return postedBy; }
    public void setPostedBy(User postedBy) { this.postedBy = postedBy; }
}
