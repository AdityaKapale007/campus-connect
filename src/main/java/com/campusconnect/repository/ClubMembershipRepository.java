package com.campusconnect.repository;

import com.campusconnect.entity.ClubMembership;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ClubMembershipRepository extends JpaRepository<ClubMembership, Long> {
    Optional<ClubMembership> findByClubIdAndUserId(Long clubId, Long userId);
    List<ClubMembership> findByUserIdOrderByCreatedAtDesc(Long userId);
    List<ClubMembership> findByClubIdOrderByCreatedAtDesc(Long clubId);
    long countByClubIdAndStatus(Long clubId, com.campusconnect.entity.enums.Enums.MembershipStatus status);
}
