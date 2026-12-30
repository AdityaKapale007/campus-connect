package com.campusconnect.controller;

import com.campusconnect.dto.common.ApiResponse;
import com.campusconnect.entity.*;
import com.campusconnect.entity.enums.Enums.*;
import com.campusconnect.mapper.DtoMapper;
import com.campusconnect.repository.*;
import com.campusconnect.security.SecurityUtils;
import com.campusconnect.service.AttendanceService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {

    private final StudentRepository studentRepository;
    private final FacultyRepository facultyRepository;
    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final SubjectRepository subjectRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final TimetableRepository timetableRepository;
    private final AssignmentRepository assignmentRepository;
    private final AssignmentSubmissionRepository submissionRepository;
    private final EventRepository eventRepository;
    private final AnnouncementRepository announcementRepository;
    private final AnnouncementReadRepository annReadRepository;
    private final NotificationRepository notificationRepository;
    private final MessageRepository messageRepository;
    private final ComplaintRepository complaintRepository;
    private final ContentReportRepository reportRepository;
    private final AttendanceService attendanceService;

    public DashboardController(StudentRepository studentRepository, FacultyRepository facultyRepository,
                               UserRepository userRepository, DepartmentRepository departmentRepository,
                               SubjectRepository subjectRepository, EnrollmentRepository enrollmentRepository,
                               TimetableRepository timetableRepository, AssignmentRepository assignmentRepository,
                               AssignmentSubmissionRepository submissionRepository, EventRepository eventRepository,
                               AnnouncementRepository announcementRepository, AnnouncementReadRepository annReadRepository,
                               NotificationRepository notificationRepository, MessageRepository messageRepository,
                               ComplaintRepository complaintRepository, ContentReportRepository reportRepository,
                               AttendanceService attendanceService) {
        this.studentRepository = studentRepository;
        this.facultyRepository = facultyRepository;
        this.userRepository = userRepository;
        this.departmentRepository = departmentRepository;
        this.subjectRepository = subjectRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.timetableRepository = timetableRepository;
        this.assignmentRepository = assignmentRepository;
        this.submissionRepository = submissionRepository;
        this.eventRepository = eventRepository;
        this.announcementRepository = announcementRepository;
        this.annReadRepository = annReadRepository;
        this.notificationRepository = notificationRepository;
        this.messageRepository = messageRepository;
        this.complaintRepository = complaintRepository;
        this.reportRepository = reportRepository;
        this.attendanceService = attendanceService;
    }

    @GetMapping("/student")
    @PreAuthorize("hasRole('STUDENT')")
    public ApiResponse<Map<String, Object>> studentDashboard() {
        Long uid = SecurityUtils.currentUserId();
        Student s = studentRepository.findByUserId(uid).orElseThrow();
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("student", DtoMapper.student(s));

        Map<String, Object> attendance = attendanceService.getStudentSummary(s.getId());
        out.put("attendance", attendance);

        DayOfWeekShort today = todayEnum();
        List<Map<String, Object>> todayClasses = (s.getClassGroup() != null && today != null)
                ? timetableRepository.findByClassGroupIdAndDayOfWeekOrderByStartTimeAsc(s.getClassGroup().getId(), today)
                        .stream().map(DtoMapper::timetable).toList()
                : List.of();
        out.put("todayTimetable", todayClasses);

        List<Long> subIds = enrollmentRepository.findByStudentIdAndActiveTrue(s.getId())
                .stream().map(e -> e.getSubject().getId()).toList();
        Set<Long> submittedIds = new HashSet<>();
        List<AssignmentSubmission> mySubs = submissionRepository.findByStudentIdOrderBySubmittedAtDesc(s.getId());
        mySubs.forEach(sub -> submittedIds.add(sub.getAssignment().getId()));

        List<Map<String, Object>> pendingAssignments = subIds.isEmpty() ? List.of() :
                assignmentRepository.findBySubjectIdInOrderByDueDateAsc(subIds).stream()
                        .filter(a -> !submittedIds.contains(a.getId()))
                        .limit(6)
                        .map(DtoMapper::assignment).toList();
        out.put("pendingAssignments", pendingAssignments);

        // Recent graded performance for chart
        List<Map<String, Object>> perf = mySubs.stream()
                .filter(sub -> sub.getMarksObtained() != null)
                .limit(6)
                .map(sub -> {
                    Map<String, Object> p = new LinkedHashMap<>();
                    p.put("title", sub.getAssignment().getTitle());
                    p.put("subjectCode", sub.getAssignment().getSubject().getCode());
                    p.put("scorePct", Math.round((sub.getMarksObtained() * 100.0 / sub.getAssignment().getMaxMarks()) * 10.0) / 10.0);
                    return p;
                }).toList();
        out.put("performance", perf);

        out.put("upcomingEvents", eventRepository.findTop5ByActiveTrueAndEventDateAfterOrderByEventDateAsc(LocalDateTime.now())
                .stream().map(e -> DtoMapper.event(e, 0, false, null)).toList());

        Set<Long> readIds = new HashSet<>();
        annReadRepository.findByUserId(uid).forEach(r -> readIds.add(r.getAnnouncement().getId()));
        out.put("latestAnnouncements", announcementRepository.search(null,
                s.getDepartment() != null ? s.getDepartment().getId() : null, null,
                org.springframework.data.domain.PageRequest.of(0, 5))
                .getContent().stream().map(a -> DtoMapper.announcement(a, readIds.contains(a.getId()))).toList());

        out.put("recentNotifications", notificationRepository.findTop50ByUserIdOrderByCreatedAtDesc(uid)
                .stream().limit(5).map(this::mapNotif).toList());
        out.put("unreadNotifications", notificationRepository.countByUserIdAndReadFlagFalse(uid));
        out.put("unreadMessages", messageRepository.countUnreadForUser(uid));
        return ApiResponse.ok(out);
    }

    @GetMapping("/faculty")
    @PreAuthorize("hasRole('FACULTY')")
    public ApiResponse<Map<String, Object>> facultyDashboard() {
        Long uid = SecurityUtils.currentUserId();
        Faculty f = facultyRepository.findByUserId(uid).orElseThrow();
        List<Subject> subjects = subjectRepository.findByFacultyId(f.getId());
        long totalStudents = subjects.stream().mapToLong(sub -> enrollmentRepository.countBySubjectIdAndActiveTrue(sub.getId())).sum();
        long pendingSubs = submissionRepository.countByAssignmentFacultyIdAndStatusIn(
                f.getId(), List.of(SubmissionStatus.SUBMITTED, SubmissionStatus.LATE));

        DayOfWeekShort today = todayEnum();
        List<Map<String, Object>> todayClasses = today == null ? List.of() :
                timetableRepository.findByFacultyIdAndDayOfWeekOrderByStartTimeAsc(f.getId(), today)
                        .stream().map(DtoMapper::timetable).toList();

        List<Map<String, Object>> subjectSummaries = new ArrayList<>();
        for (Subject sub : subjects) {
            Map<String, Object> m = DtoMapper.subject(sub);
            m.put("enrolledCount", enrollmentRepository.countBySubjectIdAndActiveTrue(sub.getId()));
            List<Map<String, Object>> rep = attendanceService.getSubjectReport(sub.getId());
            double avgPct = rep.isEmpty() ? 0.0 :
                    Math.round(rep.stream().mapToDouble(r -> (double) r.get("percentage")).average().orElse(0.0) * 100.0) / 100.0;
            m.put("avgAttendance", avgPct);
            subjectSummaries.add(m);
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("faculty", DtoMapper.faculty(f));
        out.put("assignedSubjectsCount", subjects.size());
        out.put("totalStudents", totalStudents);
        out.put("pendingSubmissions", pendingSubs);
        out.put("subjects", subjectSummaries);
        out.put("todayClasses", todayClasses);
        out.put("latestAnnouncements", announcementRepository.search(null, null, null,
                org.springframework.data.domain.PageRequest.of(0, 5))
                .getContent().stream().map(a -> DtoMapper.announcement(a, false)).toList());
        out.put("unreadNotifications", notificationRepository.countByUserIdAndReadFlagFalse(uid));
        out.put("unreadMessages", messageRepository.countUnreadForUser(uid));
        return ApiResponse.ok(out);
    }

    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Map<String, Object>> adminDashboard() {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("totalStudents", userRepository.countByRole(Role.STUDENT));
        out.put("totalFaculty", userRepository.countByRole(Role.FACULTY));
        out.put("totalAdmins", userRepository.countByRole(Role.ADMIN));
        out.put("activeUsers", userRepository.countByActiveTrue());
        out.put("totalDepartments", departmentRepository.count());
        out.put("totalSubjects", subjectRepository.count());
        out.put("totalEvents", eventRepository.count());
        out.put("totalAnnouncements", announcementRepository.count());
        out.put("openComplaints", complaintRepository.countByStatus(ComplaintStatus.OPEN));
        out.put("openReports", reportRepository.countByStatus(ReportStatus.OPEN));

        List<Map<String, Object>> deptStats = new ArrayList<>();
        for (Department d : departmentRepository.findAll()) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("department", d.getName());
            row.put("code", d.getCode());
            row.put("students", studentRepository.findByDepartmentId(d.getId()).size());
            row.put("faculty", facultyRepository.findByDepartmentId(d.getId()).size());
            row.put("subjects", subjectRepository.findByDepartmentId(d.getId()).size());
            deptStats.add(row);
        }
        out.put("departmentBreakdown", deptStats);
        out.put("recentAnnouncements", announcementRepository.search(null, null, null,
                org.springframework.data.domain.PageRequest.of(0, 5))
                .getContent().stream().map(a -> DtoMapper.announcement(a, true)).toList());
        out.put("unreadNotifications", notificationRepository.countByUserIdAndReadFlagFalse(SecurityUtils.currentUserId()));
        out.put("unreadMessages", messageRepository.countUnreadForUser(SecurityUtils.currentUserId()));
        return ApiResponse.ok(out);
    }

    private Map<String, Object> mapNotif(Notification n) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", n.getId());
        m.put("title", n.getTitle());
        m.put("message", n.getMessage());
        m.put("type", n.getType().name());
        m.put("linkSection", n.getLinkSection());
        m.put("read", n.isReadFlag());
        m.put("createdAt", n.getCreatedAt());
        return m;
    }

    private DayOfWeekShort todayEnum() {
        DayOfWeek dow = LocalDate.now().getDayOfWeek();
        return switch (dow) {
            case MONDAY -> DayOfWeekShort.MONDAY;
            case TUESDAY -> DayOfWeekShort.TUESDAY;
            case WEDNESDAY -> DayOfWeekShort.WEDNESDAY;
            case THURSDAY -> DayOfWeekShort.THURSDAY;
            case FRIDAY -> DayOfWeekShort.FRIDAY;
            case SATURDAY -> DayOfWeekShort.SATURDAY;
            default -> null;
        };
    }
}
