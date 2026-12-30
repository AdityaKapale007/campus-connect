package com.campusconnect.repository;

import com.campusconnect.entity.ClaimRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ClaimRequestRepository extends JpaRepository<ClaimRequest, Long> {
    List<ClaimRequest> findByItemIdOrderByCreatedAtDesc(Long itemId);
    List<ClaimRequest> findByClaimantIdOrderByCreatedAtDesc(Long claimantId);
    List<ClaimRequest> findAllByOrderByCreatedAtDesc();
}
