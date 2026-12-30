package com.campusconnect.repository;

import com.campusconnect.entity.Attendance;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {
    List<Attendance> findByStudentIdOrderByLectureDateDesc(Long studentId);
    List<Attendance> findByStudentIdAndSubjectIdOrderByLectureDateDesc(Long studentId, Long subjectId);
    List<Attendance> findBySubjectIdAndLectureDate(Long subjectId, LocalDate date);
    List<Attendance> findBySubjectIdOrderByLectureDateDesc(Long subjectId);
    Optional<Attendance> findByStudentIdAndSubjectIdAndLectureDate(Long studentId, Long subjectId, LocalDate date);
}
