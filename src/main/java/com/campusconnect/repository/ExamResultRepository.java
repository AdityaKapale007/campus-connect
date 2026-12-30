package com.campusconnect.repository;

import com.campusconnect.entity.ExamResult;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ExamResultRepository extends JpaRepository<ExamResult, Long> {
    List<ExamResult> findByStudentIdOrderByExaminationExamDateDesc(Long studentId);
    List<ExamResult> findByExaminationId(Long examId);
    Optional<ExamResult> findByExaminationIdAndStudentId(Long examId, Long studentId);
}
