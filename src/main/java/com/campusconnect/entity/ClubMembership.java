package com.campusconnect.entity;

import com.campusconnect.entity.enums.Enums.MembershipStatus;
import jakarta.persistence.*;

@Entity
@Table(name = "club_memberships", uniqueConstraints = {
        @UniqueConstraint(name = "uk_club_member", columnNames = {"club_id", "user_id"})
})
public class ClubMembership extends BaseEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "club_id", nullable = false)
    private Club club;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "role_in_club", nullable = false, length = 60)
    private String roleInClub = "MEMBER";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MembershipStatus status = MembershipStatus.PENDING;

    @Column(length = 400)
    private String motivation;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Club getClub() { return club; }
    public void setClub(Club club) { this.club = club; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public String getRoleInClub() { return roleInClub; }
    public void setRoleInClub(String roleInClub) { this.roleInClub = roleInClub; }
    public MembershipStatus getStatus() { return status; }
    public void setStatus(MembershipStatus status) { this.status = status; }
    public String getMotivation() { return motivation; }
    public void setMotivation(String motivation) { this.motivation = motivation; }
}
