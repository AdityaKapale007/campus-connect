package com.campusconnect.repository;

import com.campusconnect.entity.ContentReport;
import com.campusconnect.entity.enums.Enums.ReportStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ContentReportRepository extends JpaRepository<ContentReport, Long> {
    List<ContentReport> findAllByOrderByCreatedAtDesc();
    List<ContentReport> findByStatusOrderByCreatedAtDesc(ReportStatus status);
    long countByStatus(ReportStatus status);
}
