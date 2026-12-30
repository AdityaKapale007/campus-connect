package com.campusconnect.repository;

import com.campusconnect.entity.AssignmentSubmission;
import com.campusconnect.entity.enums.Enums.SubmissionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AssignmentSubmissionRepository extends JpaRepository<AssignmentSubmission, Long> {
    Optional<AssignmentSubmission> findByAssignmentIdAndStudentId(Long assignmentId, Long studentId);
    List<AssignmentSubmission> findByAssignmentIdOrderBySubmittedAtDesc(Long assignmentId);
    List<AssignmentSubmission> findByStudentIdOrderBySubmittedAtDesc(Long studentId);
    long countByAssignmentFacultyIdAndStatusIn(Long facultyId, List<SubmissionStatus> statuses);
}
