package com.campusconnect.repository;

import com.campusconnect.entity.AnnouncementRead;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AnnouncementReadRepository extends JpaRepository<AnnouncementRead, Long> {
    boolean existsByAnnouncementIdAndUserId(Long announcementId, Long userId);
    List<AnnouncementRead> findByUserId(Long userId);
}
