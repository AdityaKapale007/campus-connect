package com.campusconnect.repository;

import com.campusconnect.entity.Timetable;
import com.campusconnect.entity.enums.Enums.DayOfWeekShort;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TimetableRepository extends JpaRepository<Timetable, Long> {
    List<Timetable> findByClassGroupIdOrderByDayOfWeekAscStartTimeAsc(Long classId);
    List<Timetable> findByClassGroupIdAndDayOfWeekOrderByStartTimeAsc(Long classId, DayOfWeekShort day);
    List<Timetable> findByFacultyIdOrderByDayOfWeekAscStartTimeAsc(Long facultyId);
    List<Timetable> findByFacultyIdAndDayOfWeekOrderByStartTimeAsc(Long facultyId, DayOfWeekShort day);
}
