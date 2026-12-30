package com.campusconnect.repository;

import com.campusconnect.entity.JobApplication;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface JobApplicationRepository extends JpaRepository<JobApplication, Long> {
    Optional<JobApplication> findByOpportunityIdAndStudentId(Long opportunityId, Long studentId);
    List<JobApplication> findByStudentIdOrderByCreatedAtDesc(Long studentId);
    List<JobApplication> findByOpportunityIdOrderByCreatedAtDesc(Long opportunityId);
    long countByOpportunityId(Long opportunityId);
}
