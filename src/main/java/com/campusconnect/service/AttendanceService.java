package com.campusconnect.service;

import com.campusconnect.config.AppProperties;
import com.campusconnect.entity.Attendance;
import com.campusconnect.entity.Enrollment;
import com.campusconnect.entity.Faculty;
import com.campusconnect.entity.Student;
import com.campusconnect.entity.Subject;
import com.campusconnect.entity.enums.Enums.AttendanceStatus;
import com.campusconnect.entity.enums.Enums.NotificationType;
import com.campusconnect.exception.BadRequestException;
import com.campusconnect.exception.ForbiddenException;
import com.campusconnect.exception.ResourceNotFoundException;
import com.campusconnect.repository.AttendanceRepository;
import com.campusconnect.repository.EnrollmentRepository;
import com.campusconnect.repository.FacultyRepository;
import com.campusconnect.repository.PlatformSettingRepository;
import com.campusconnect.repository.StudentRepository;
import com.campusconnect.repository.SubjectRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class AttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final StudentRepository studentRepository;
    private final SubjectRepository subjectRepository;
    private final FacultyRepository facultyRepository;
    private final PlatformSettingRepository settingRepository;
    private final NotificationService notificationService;
    private final AppProperties appProperties;

    public AttendanceService(AttendanceRepository attendanceRepository,
                             EnrollmentRepository enrollmentRepository,
                             StudentRepository studentRepository,
                             SubjectRepository subjectRepository,
                             FacultyRepository facultyRepository,
                             PlatformSettingRepository settingRepository,
                             NotificationService notificationService,
                             AppProperties appProperties) {
        this.attendanceRepository = attendanceRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.studentRepository = studentRepository;
        this.subjectRepository = subjectRepository;
        this.facultyRepository = facultyRepository;
        this.settingRepository = settingRepository;
        this.notificationService = notificationService;
        this.appProperties = appProperties;
    }

    public double getGlobalMinAttendance() {
        return settingRepository.findBySettingKey("attendance.min_percentage")
                .map(s -> {
                    try { return Double.parseDouble(s.getSettingValue()); }
                    catch (NumberFormatException e) { return appProperties.getAttendance().getDefaultMinPercentage(); }
                })
                .orElse(appProperties.getAttendance().getDefaultMinPercentage());
    }

    /**
     * Pure calculation helper: calculates how many consecutive lectures a student
     * must attend to reach targetPct (0 < targetPct < 100), or how many lectures
     * they can safely miss while staying >= targetPct.
     */
    public AttendanceCalculation calculateTarget(int attended, int total, double targetPct) {
        if (total < 0 || attended < 0 || attended > total) {
            throw new BadRequestException("Attended lectures must be between 0 and total lectures");
        }
        if (targetPct <= 0 || targetPct >= 100) {
            throw new BadRequestException("Target attendance percentage must be between 1 and 99");
        }
        double currentPct = total == 0 ? 0.0 : roundTwo((attended * 100.0) / total);
        double t = targetPct / 100.0;
        int needed = 0;
        int canMiss = 0;

        if (total == 0) {
            needed = 1;
        } else if (currentPct < targetPct) {
            // (attended + x) / (total + x) >= t  =>  x >= (t*total - attended) / (1 - t)
            double raw = (t * total - attended) / (1.0 - t);
            needed = Math.max(0, (int) Math.ceil(raw - 1e-9));
        } else {
            // attended / (total + y) >= t  =>  y <= attended / t - total
            double raw = (attended / t) - total;
            canMiss = Math.max(0, (int) Math.floor(raw + 1e-9));
        }
        return new AttendanceCalculation(attended, total, currentPct, targetPct, currentPct < targetPct, needed, canMiss);
    }

    public Map<String, Object> getStudentSummary(Long studentId) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student", studentId));
        List<Enrollment> enrollments = enrollmentRepository.findByStudentIdAndActiveTrue(studentId);
        List<Attendance> allRecords = attendanceRepository.findByStudentIdOrderByLectureDateDesc(studentId);
        double globalMin = getGlobalMinAttendance();

        Map<Long, List<Attendance>> bySubject = allRecords.stream()
                .collect(Collectors.groupingBy(a -> a.getSubject().getId()));

        List<Map<String, Object>> subjects = new ArrayList<>();
        int grandTotal = 0;
        int grandAttended = 0;
        int shortageCount = 0;

        for (Enrollment e : enrollments) {
            Subject sub = e.getSubject();
            List<Attendance> recs = bySubject.getOrDefault(sub.getId(), List.of());
            int total = recs.size();
            int attended = (int) recs.stream()
                    .filter(r -> r.getStatus() == AttendanceStatus.PRESENT || r.getStatus() == AttendanceStatus.LATE || r.getStatus() == AttendanceStatus.EXCUSED)
                    .count();
            int missed = total - attended;
            double reqPct = sub.getMinAttendancePercentage() > 0 ? sub.getMinAttendancePercentage() : globalMin;
            AttendanceCalculation calc = calculateTarget(attended, total, reqPct);
            if (total > 0 && calc.belowTarget()) shortageCount++;

            grandTotal += total;
            grandAttended += attended;

            Map<String, Object> row = new LinkedHashMap<>();
            row.put("subjectId", sub.getId());
            row.put("subjectCode", sub.getCode());
            row.put("subjectName", sub.getName());
            row.put("facultyName", sub.getFaculty() != null ? sub.getFaculty().getUser().getFullName() : "TBA");
            row.put("totalLectures", total);
            row.put("attendedLectures", attended);
            row.put("missedLectures", missed);
            row.put("percentage", calc.currentPercentage());
            row.put("minRequired", reqPct);
            row.put("shortage", total > 0 && calc.belowTarget());
            row.put("classesNeeded", calc.classesNeeded());
            row.put("classesCanMiss", calc.classesCanMiss());
            subjects.add(row);
        }

        // Monthly breakdown
        Map<String, int[]> monthlyMap = new TreeMap<>();
        for (Attendance r : allRecords) {
            String ym = YearMonth.from(r.getLectureDate()).toString();
            int[] arr = monthlyMap.computeIfAbsent(ym, k -> new int[2]);
            arr[1]++;
            if (r.getStatus() == AttendanceStatus.PRESENT || r.getStatus() == AttendanceStatus.LATE || r.getStatus() == AttendanceStatus.EXCUSED) {
                arr[0]++;
            }
        }
        List<Map<String, Object>> monthly = new ArrayList<>();
        monthlyMap.forEach((month, counts) -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("month", month);
            m.put("attended", counts[0]);
            m.put("total", counts[1]);
            m.put("percentage", counts[1] == 0 ? 0.0 : roundTwo((counts[0] * 100.0) / counts[1]));
            monthly.add(m);
        });

        double overallPct = grandTotal == 0 ? 0.0 : roundTwo((grandAttended * 100.0) / grandTotal);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("studentId", student.getId());
        result.put("studentName", student.getUser().getFullName());
        result.put("rollNumber", student.getRollNumber());
        result.put("overallPercentage", overallPct);
        result.put("totalLectures", grandTotal);
        result.put("attendedLectures", grandAttended);
        result.put("missedLectures", grandTotal - grandAttended);
        result.put("minRequired", globalMin);
        result.put("shortageCount", shortageCount);
        result.put("subjects", subjects);
        result.put("monthly", monthly);
        return result;
    }

    @Transactional
    public List<Map<String, Object>> markAttendance(Long subjectId, LocalDate date, List<MarkEntry> entries,
                                                    Long actorUserId, boolean isAdmin) {
        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new ResourceNotFoundException("Subject", subjectId));
        Faculty faculty = null;
        if (!isAdmin) {
            faculty = facultyRepository.findByUserId(actorUserId)
                    .orElseThrow(() -> new ForbiddenException("Faculty profile not found"));
            if (subject.getFaculty() == null || !subject.getFaculty().getId().equals(faculty.getId())) {
                throw new ForbiddenException("You are only authorized to mark attendance for your assigned subjects");
            }
        } else {
            faculty = subject.getFaculty();
        }

        List<Map<String, Object>> saved = new ArrayList<>();
        for (MarkEntry entry : entries) {
            Student student = studentRepository.findById(entry.studentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Student", entry.studentId()));
            Attendance record = attendanceRepository
                    .findByStudentIdAndSubjectIdAndLectureDate(student.getId(), subject.getId(), date)
                    .orElseGet(Attendance::new);
            record.setStudent(student);
            record.setSubject(subject);
            record.setFaculty(faculty);
            record.setLectureDate(date);
            record.setStatus(entry.status());
            record.setRemarks(entry.remarks());
            Attendance persisted = attendanceRepository.save(record);

            if (entry.status() == AttendanceStatus.ABSENT) {
                notificationService.notifyUser(
                        student.getUser(),
                        "Attendance Alert: " + subject.getCode(),
                        "You were marked ABSENT for " + subject.getName() + " on " + date + ".",
                        NotificationType.ATTENDANCE,
                        "attendance"
                );
            }

            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", persisted.getId());
            m.put("studentId", student.getId());
            m.put("studentName", student.getUser().getFullName());
            m.put("rollNumber", student.getRollNumber());
            m.put("status", persisted.getStatus().name());
            m.put("lectureDate", persisted.getLectureDate().toString());
            saved.add(m);
        }
        return saved;
    }

    public List<Map<String, Object>> getSubjectReport(Long subjectId) {
        subjectRepository.findById(subjectId)
                .orElseThrow(() -> new ResourceNotFoundException("Subject", subjectId));
        List<Enrollment> enrollments = enrollmentRepository.findBySubjectIdAndActiveTrue(subjectId);
        List<Attendance> recs = attendanceRepository.findBySubjectIdOrderByLectureDateDesc(subjectId);
        double globalMin = getGlobalMinAttendance();
        Map<Long, List<Attendance>> byStudent = recs.stream().collect(Collectors.groupingBy(a -> a.getStudent().getId()));

        List<Map<String, Object>> report = new ArrayList<>();
        for (Enrollment e : enrollments) {
            Student s = e.getStudent();
            List<Attendance> sr = byStudent.getOrDefault(s.getId(), List.of());
            int total = sr.size();
            int attended = (int) sr.stream()
                    .filter(r -> r.getStatus() == AttendanceStatus.PRESENT || r.getStatus() == AttendanceStatus.LATE || r.getStatus() == AttendanceStatus.EXCUSED)
                    .count();
            double pct = total == 0 ? 0.0 : roundTwo((attended * 100.0) / total);
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("studentId", s.getId());
            row.put("rollNumber", s.getRollNumber());
            row.put("studentName", s.getUser().getFullName());
            row.put("email", s.getUser().getEmail());
            row.put("totalLectures", total);
            row.put("attendedLectures", attended);
            row.put("missedLectures", total - attended);
            row.put("percentage", pct);
            row.put("shortage", total > 0 && pct < globalMin);
            report.add(row);
        }
        return report;
    }

    private double roundTwo(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    public record MarkEntry(Long studentId, AttendanceStatus status, String remarks) {}

    public record AttendanceCalculation(int attended, int total, double currentPercentage,
                                        double targetPercentage, boolean belowTarget,
                                        int classesNeeded, int classesCanMiss) {}
}
