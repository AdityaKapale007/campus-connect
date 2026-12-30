package com.campusconnect.entity;

import com.campusconnect.entity.enums.Enums.ApplicationStatus;
import jakarta.persistence.*;

@Entity
@Table(name = "job_applications", uniqueConstraints = {
        @UniqueConstraint(name = "uk_job_app", columnNames = {"opportunity_id", "student_id"})
})
public class JobApplication extends BaseEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "opportunity_id", nullable = false)
    private PlacementOpportunity opportunity;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @Column(name = "cover_note", columnDefinition = "TEXT")
    private String coverNote;

    @Column(name = "resume_original_name", length = 255)
    private String resumeOriginalName;

    @Column(name = "resume_stored_name", length = 255)
    private String resumeStoredName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private ApplicationStatus status = ApplicationStatus.APPLIED;

    @Column(name = "status_note", length = 400)
    private String statusNote;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public PlacementOpportunity getOpportunity() { return opportunity; }
    public void setOpportunity(PlacementOpportunity opportunity) { this.opportunity = opportunity; }
    public Student getStudent() { return student; }
    public void setStudent(Student student) { this.student = student; }
    public String getCoverNote() { return coverNote; }
    public void setCoverNote(String coverNote) { this.coverNote = coverNote; }
    public String getResumeOriginalName() { return resumeOriginalName; }
    public void setResumeOriginalName(String resumeOriginalName) { this.resumeOriginalName = resumeOriginalName; }
    public String getResumeStoredName() { return resumeStoredName; }
    public void setResumeStoredName(String resumeStoredName) { this.resumeStoredName = resumeStoredName; }
    public ApplicationStatus getStatus() { return status; }
    public void setStatus(ApplicationStatus status) { this.status = status; }
    public String getStatusNote() { return statusNote; }
    public void setStatusNote(String statusNote) { this.statusNote = statusNote; }
}
