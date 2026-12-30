package com.campusconnect.repository;

import com.campusconnect.entity.Examination;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ExaminationRepository extends JpaRepository<Examination, Long> {
    List<Examination> findAllByOrderByExamDateAsc();
    List<Examination> findByClassGroupIdOrderByExamDateAsc(Long classId);
    List<Examination> findBySubjectIdInOrderByExamDateAsc(List<Long> subjectIds);
}
