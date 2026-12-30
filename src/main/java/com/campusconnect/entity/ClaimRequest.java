package com.campusconnect.entity;

import com.campusconnect.entity.enums.Enums.ClaimStatus;
import jakarta.persistence.*;

@Entity
@Table(name = "claim_requests")
public class ClaimRequest extends BaseEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "item_id", nullable = false)
    private LostFoundItem item;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "claimant_id", nullable = false)
    private User claimant;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String message;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ClaimStatus status = ClaimStatus.PENDING;

    @Column(name = "reviewer_note", length = 500)
    private String reviewerNote;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public LostFoundItem getItem() { return item; }
    public void setItem(LostFoundItem item) { this.item = item; }
    public User getClaimant() { return claimant; }
    public void setClaimant(User claimant) { this.claimant = claimant; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public ClaimStatus getStatus() { return status; }
    public void setStatus(ClaimStatus status) { this.status = status; }
    public String getReviewerNote() { return reviewerNote; }
    public void setReviewerNote(String reviewerNote) { this.reviewerNote = reviewerNote; }
}
