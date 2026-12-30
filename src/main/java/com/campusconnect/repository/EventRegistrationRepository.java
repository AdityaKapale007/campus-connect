package com.campusconnect.repository;

import com.campusconnect.entity.EventRegistration;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface EventRegistrationRepository extends JpaRepository<EventRegistration, Long> {
    Optional<EventRegistration> findByEventIdAndUserId(Long eventId, Long userId);
    Optional<EventRegistration> findByQrCodeToken(String qrCodeToken);
    List<EventRegistration> findByUserIdOrderByCreatedAtDesc(Long userId);
    List<EventRegistration> findByEventIdOrderByCreatedAtDesc(Long eventId);
    long countByEventId(Long eventId);
}
