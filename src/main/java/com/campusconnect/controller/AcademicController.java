package com.campusconnect.controller;

import com.campusconnect.dto.common.ApiResponse;
import com.campusconnect.dto.common.PageResponse;
import com.campusconnect.entity.*;
import com.campusconnect.entity.enums.Enums.*;
import com.campusconnect.exception.BadRequestException;
import com.campusconnect.exception.ForbiddenException;
import com.campusconnect.exception.ResourceNotFoundException;
import com.campusconnect.mapper.DtoMapper;
import com.campusconnect.repository.*;
import com.campusconnect.security.SecurityUtils;
import com.campusconnect.service.AttendanceService;
import com.campusconnect.service.AuditLogService;
import com.campusconnect.service.FileStorageService;
import com.campusconnect.service.NotificationService;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.PageRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

@RestController
@RequestMapping("/api/v1/academic")
public class AcademicController {

    private final SubjectRepository subjectRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final StudentRepository studentRepository;
    private final FacultyRepository facultyRepository;
    private final ClassGroupRepository classGroupRepository;
    private final TimetableRepository timetableRepository;
    private final AttendanceService attendanceService;
    private final AttendanceRepository attendanceRepository;
    private final StudyMaterialRepository materialRepository;
    private final AssignmentRepository assignmentRepository;
    private final AssignmentSubmissionRepository submissionRepository;
    private final ExaminationRepository examRepository;
    private final ExamResultRepository examResultRepository;
    private final FileStorageService fileStorageService;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;

    public AcademicController(SubjectRepository subjectRepository, EnrollmentRepository enrollmentRepository,
                              StudentRepository studentRepository, FacultyRepository facultyRepository,
                              ClassGroupRepository classGroupRepository, TimetableRepository timetableRepository,
                              AttendanceService attendanceService, AttendanceRepository attendanceRepository,
                              StudyMaterialRepository materialRepository, AssignmentRepository assignmentRepository,
                              AssignmentSubmissionRepository submissionRepository, ExaminationRepository examRepository,
                              ExamResultRepository examResultRepository, FileStorageService fileStorageService,
                              NotificationService notificationService, AuditLogService auditLogService) {
        this.subjectRepository = subjectRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.studentRepository = studentRepository;
        this.facultyRepository = facultyRepository;
        this.classGroupRepository = classGroupRepository;
        this.timetableRepository = timetableRepository;
        this.attendanceService = attendanceService;
        this.attendanceRepository = attendanceRepository;
        this.materialRepository = materialRepository;
        this.assignmentRepository = assignmentRepository;
        this.submissionRepository = submissionRepository;
        this.examRepository = examRepository;
        this.examResultRepository = examResultRepository;
        this.fileStorageService = fileStorageService;
        this.notificationService = notificationService;
        this.auditLogService = auditLogService;
    }

    // ---------- SUBJECTS ----------
    @GetMapping("/subjects")
    public ApiResponse<List<Map<String, Object>>> mySubjects() {
        List<Subject> list;
        if (SecurityUtils.isAdmin()) {
            list = subjectRepository.findAll();
        } else if (SecurityUtils.isFaculty()) {
            Faculty f = facultyRepository.findByUserId(SecurityUtils.currentUserId()).orElseThrow();
            list = subjectRepository.findByFacultyId(f.getId());
        } else {
            Student s = studentRepository.findByUserId(SecurityUtils.currentUserId()).orElseThrow();
            list = enrollmentRepository.findByStudentIdAndActiveTrue(s.getId()).stream().map(Enrollment::getSubject).toList();
        }
        return ApiResponse.ok(list.stream().map(DtoMapper::subject).toList());
    }

    @GetMapping("/subjects/{subjectId}/students")
    @PreAuthorize("hasAnyRole('FACULTY','ADMIN')")
    public ApiResponse<List<Map<String, Object>>> subjectStudents(@PathVariable Long subjectId) {
        return ApiResponse.ok(enrollmentRepository.findBySubjectIdAndActiveTrue(subjectId).stream()
                .map(e -> DtoMapper.student(e.getStudent())).toList());
    }

    // ---------- ATTENDANCE ----------
    @GetMapping("/attendance/me")
    @PreAuthorize("hasRole('STUDENT')")
    public ApiResponse<Map<String, Object>> myAttendance() {
        Student s = studentRepository.findByUserId(SecurityUtils.currentUserId()).orElseThrow();
        return ApiResponse.ok(attendanceService.getStudentSummary(s.getId()));
    }

    @GetMapping("/attendance/calculator")
    public ApiResponse<AttendanceService.AttendanceCalculation> calculator(
            @RequestParam int attended, @RequestParam int total,
            @RequestParam(defaultValue = "75") double target) {
        return ApiResponse.ok(attendanceService.calculateTarget(attended, total, target));
    }

    @GetMapping("/attendance/subject/{subjectId}/report")
    @PreAuthorize("hasAnyRole('FACULTY','ADMIN')")
    public ApiResponse<List<Map<String, Object>>> subjectAttendanceReport(@PathVariable Long subjectId) {
        return ApiResponse.ok(attendanceService.getSubjectReport(subjectId));
    }

    @GetMapping("/attendance/subject/{subjectId}/date/{date}")
    @PreAuthorize("hasAnyRole('FACULTY','ADMIN')")
    public ApiResponse<List<Map<String, Object>>> subjectAttendanceByDate(
            @PathVariable Long subjectId, @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        List<Attendance> list = attendanceRepository.findBySubjectIdAndLectureDate(subjectId, date);
        return ApiResponse.ok(list.stream().map(a -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("studentId", a.getStudent().getId());
            m.put("rollNumber", a.getStudent().getRollNumber());
            m.put("studentName", a.getStudent().getUser().getFullName());
            m.put("status", a.getStatus().name());
            m.put("remarks", a.getRemarks());
            return m;
        }).toList());
    }

    @PostMapping("/attendance/mark")
    @PreAuthorize("hasAnyRole('FACULTY','ADMIN')")
    public ApiResponse<List<Map<String, Object>>> markAttendance(@RequestBody MarkAttendanceRequest req) {
        var entries = req.records().stream()
                .map(r -> new AttendanceService.MarkEntry(r.studentId(), AttendanceStatus.valueOf(r.status().toUpperCase()), r.remarks()))
                .toList();
        var saved = attendanceService.markAttendance(req.subjectId(), req.lectureDate(), entries,
                SecurityUtils.currentUserId(), SecurityUtils.isAdmin());
        auditLogService.log("MARK_ATTENDANCE", "Subject", req.subjectId(), "Date=" + req.lectureDate() + " count=" + saved.size());
        return ApiResponse.ok("Attendance saved successfully", saved);
    }

    // ---------- TIMETABLE ----------
    @GetMapping("/timetable")
    public ApiResponse<List<Map<String, Object>>> timetable(@RequestParam(required = false) Long classId,
                                                            @RequestParam(required = false) String day) {
        DayOfWeekShort dow = (day == null || day.isBlank()) ? null : DayOfWeekShort.valueOf(day.toUpperCase());
        List<Timetable> list;
        if (SecurityUtils.isStudent() && classId == null) {
            Student s = studentRepository.findByUserId(SecurityUtils.currentUserId()).orElseThrow();
            if (s.getClassGroup() == null) return ApiResponse.ok(List.of());
            classId = s.getClassGroup().getId();
        }
        if (SecurityUtils.isFaculty() && classId == null) {
            Faculty f = facultyRepository.findByUserId(SecurityUtils.currentUserId()).orElseThrow();
            list = dow == null ? timetableRepository.findByFacultyIdOrderByDayOfWeekAscStartTimeAsc(f.getId())
                    : timetableRepository.findByFacultyIdAndDayOfWeekOrderByStartTimeAsc(f.getId(), dow);
        } else if (classId != null) {
            list = dow == null ? timetableRepository.findByClassGroupIdOrderByDayOfWeekAscStartTimeAsc(classId)
                    : timetableRepository.findByClassGroupIdAndDayOfWeekOrderByStartTimeAsc(classId, dow);
        } else {
            list = timetableRepository.findAll();
        }
        return ApiResponse.ok(list.stream().map(DtoMapper::timetable).toList());
    }

    @PostMapping("/timetable")
    @PreAuthorize("hasAnyRole('FACULTY','ADMIN')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> createTimetable(@RequestBody Map<String, Object> body) {
        ClassGroup cg = classGroupRepository.findById(Long.parseLong(String.valueOf(body.get("classId"))))
                .orElseThrow(() -> new ResourceNotFoundException("Class", body.get("classId")));
        Subject sub = subjectRepository.findById(Long.parseLong(String.valueOf(body.get("subjectId"))))
                .orElseThrow(() -> new ResourceNotFoundException("Subject", body.get("subjectId")));
        Timetable tt = new Timetable();
        tt.setClassGroup(cg);
        tt.setSubject(sub);
        tt.setFaculty(sub.getFaculty());
        tt.setDayOfWeek(DayOfWeekShort.valueOf(String.valueOf(body.get("dayOfWeek")).toUpperCase()));
        tt.setStartTime(LocalTime.parse(String.valueOf(body.get("startTime"))));
        tt.setEndTime(LocalTime.parse(String.valueOf(body.get("endTime"))));
        tt.setRoom(String.valueOf(body.get("room")));
        tt.setSessionType(String.valueOf(body.getOrDefault("sessionType", "LECTURE")));
        tt.setNotes(body.get("notes") == null ? null : String.valueOf(body.get("notes")));
        tt = timetableRepository.save(tt);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Timetable slot added", DtoMapper.timetable(tt)));
    }

    @PutMapping("/timetable/{id}")
    @PreAuthorize("hasAnyRole('FACULTY','ADMIN')")
    public ApiResponse<Map<String, Object>> updateTimetable(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Timetable tt = timetableRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Timetable", id));
        if (body.get("classId") != null && !String.valueOf(body.get("classId")).isBlank()) {
            tt.setClassGroup(classGroupRepository.findById(Long.parseLong(String.valueOf(body.get("classId"))))
                    .orElseThrow(() -> new ResourceNotFoundException("Class", body.get("classId"))));
        }
        if (body.get("subjectId") != null && !String.valueOf(body.get("subjectId")).isBlank()) {
            Subject sub = subjectRepository.findById(Long.parseLong(String.valueOf(body.get("subjectId"))))
                    .orElseThrow(() -> new ResourceNotFoundException("Subject", body.get("subjectId")));
            tt.setSubject(sub);
            tt.setFaculty(sub.getFaculty());
        }
        if (body.get("dayOfWeek") != null) tt.setDayOfWeek(DayOfWeekShort.valueOf(String.valueOf(body.get("dayOfWeek")).toUpperCase()));
        if (body.get("startTime") != null) tt.setStartTime(LocalTime.parse(String.valueOf(body.get("startTime"))));
        if (body.get("endTime") != null) tt.setEndTime(LocalTime.parse(String.valueOf(body.get("endTime"))));
        if (body.get("room") != null) tt.setRoom(String.valueOf(body.get("room")));
        if (body.get("sessionType") != null) tt.setSessionType(String.valueOf(body.get("sessionType")));
        if (body.containsKey("notes")) tt.setNotes(body.get("notes") == null ? null : String.valueOf(body.get("notes")));
        tt = timetableRepository.save(tt);
        return ApiResponse.ok("Timetable slot updated", DtoMapper.timetable(tt));
    }

    @DeleteMapping("/timetable/{id}")
    @PreAuthorize("hasAnyRole('FACULTY','ADMIN')")
    public ApiResponse<Void> deleteTimetable(@PathVariable Long id) {
        timetableRepository.deleteById(id);
        return ApiResponse.message("Timetable slot removed");
    }

    // ---------- STUDY MATERIALS ----------
    @GetMapping("/materials")
    public ApiResponse<PageResponse<Map<String, Object>>> listMaterials(
            @RequestParam(required = false) Long subjectId,
            @RequestParam(required = false) Integer semester,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        String cleanQ = (q == null || q.isBlank()) ? null : q.trim();
        return ApiResponse.ok(PageResponse.from(
                materialRepository.search(subjectId, semester, cleanQ, PageRequest.of(page, size)),
                DtoMapper::studyMaterial));
    }

    @PostMapping(value = "/materials", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('FACULTY','ADMIN')")
    @Transactional
    public ResponseEntity<ApiResponse<Map<String, Object>>> uploadMaterial(
            @RequestParam String title,
            @RequestParam(required = false) String description,
            @RequestParam Long subjectId,
            @RequestParam(defaultValue = "NOTES") String category,
            @RequestParam("file") MultipartFile file) {
        Subject sub = subjectRepository.findById(subjectId).orElseThrow(() -> new ResourceNotFoundException("Subject", subjectId));
        Faculty faculty = resolveFacultyForAction(sub);
        FileStorageService.StoredFile stored = fileStorageService.store(file, "materials", FileStorageService.DOCUMENT_EXTENSIONS);

        StudyMaterial m = new StudyMaterial();
        m.setTitle(title.trim());
        m.setDescription(description);
        m.setSubject(sub);
        m.setFaculty(faculty);
        m.setSemester(sub.getSemester());
        m.setCategory(category);
        m.setOriginalFileName(stored.originalName());
        m.setStoredFileName(stored.storedPath());
        m.setFileType(stored.fileType());
        m.setFileSize(stored.fileSize());
        m = materialRepository.save(m);

        auditLogService.log("UPLOAD_MATERIAL", "StudyMaterial", m.getId(), m.getTitle());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Study material uploaded", DtoMapper.studyMaterial(m)));
    }

    @GetMapping("/materials/{id}/download")
    public ResponseEntity<Resource> downloadMaterial(@PathVariable Long id) {
        StudyMaterial m = materialRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("StudyMaterial", id));
        m.setDownloadCount(m.getDownloadCount() + 1);
        materialRepository.save(m);
        Resource res = fileStorageService.loadAsResource(m.getStoredFileName());
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(fileStorageService.contentTypeFor(m.getStoredFileName())))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + m.getOriginalFileName() + "\"")
                .body(res);
    }

    @PutMapping("/materials/{id}")
    @PreAuthorize("hasAnyRole('FACULTY','ADMIN')")
    public ApiResponse<Map<String, Object>> updateMaterial(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        StudyMaterial m = materialRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("StudyMaterial", id));
        if (!SecurityUtils.isAdmin()) {
            Faculty f = facultyRepository.findByUserId(SecurityUtils.currentUserId()).orElseThrow();
            if (!m.getFaculty().getId().equals(f.getId())) throw new ForbiddenException("You can only edit your own study materials");
        }
        if (body.get("title") != null && !String.valueOf(body.get("title")).isBlank()) m.setTitle(String.valueOf(body.get("title")).trim());
        if (body.containsKey("description")) m.setDescription(body.get("description") == null ? null : String.valueOf(body.get("description")));
        if (body.get("category") != null && !String.valueOf(body.get("category")).isBlank()) m.setCategory(String.valueOf(body.get("category")));
        if (body.get("subjectId") != null && !String.valueOf(body.get("subjectId")).isBlank()) {
            Subject sub = subjectRepository.findById(Long.parseLong(String.valueOf(body.get("subjectId"))))
                    .orElseThrow(() -> new ResourceNotFoundException("Subject", body.get("subjectId")));
            m.setSubject(sub);
            m.setSemester(sub.getSemester());
        }
        m = materialRepository.save(m);
        auditLogService.log("UPDATE_MATERIAL", "StudyMaterial", m.getId(), m.getTitle());
        return ApiResponse.ok("Study material updated", DtoMapper.studyMaterial(m));
    }

    @DeleteMapping("/materials/{id}")
    @PreAuthorize("hasAnyRole('FACULTY','ADMIN')")
    public ApiResponse<Void> deleteMaterial(@PathVariable Long id) {
        StudyMaterial m = materialRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("StudyMaterial", id));
        if (!SecurityUtils.isAdmin()) {
            Faculty f = facultyRepository.findByUserId(SecurityUtils.currentUserId()).orElseThrow();
            if (!m.getFaculty().getId().equals(f.getId())) throw new ForbiddenException("You can only delete your own study materials");
        }
        fileStorageService.deleteQuietly(m.getStoredFileName());
        materialRepository.delete(m);
        return ApiResponse.message("Study material deleted");
    }

    // ---------- ASSIGNMENTS & SUBMISSIONS ----------
    @GetMapping("/assignments")
    public ApiResponse<PageResponse<Map<String, Object>>> listAssignments(
            @RequestParam(required = false) Long subjectId,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Long facFilter = null;
        if (SecurityUtils.isFaculty()) {
            facFilter = facultyRepository.findByUserId(SecurityUtils.currentUserId()).map(Faculty::getId).orElse(null);
        }
        String cleanQ = (q == null || q.isBlank()) ? null : q.trim();
        var pageRes = assignmentRepository.search(subjectId, facFilter, cleanQ, PageRequest.of(page, size));
        Map<Long, AssignmentSubmission> mySubs = new HashMap<>();
        if (SecurityUtils.isStudent()) {
            Student s = studentRepository.findByUserId(SecurityUtils.currentUserId()).orElseThrow();
            submissionRepository.findByStudentIdOrderBySubmittedAtDesc(s.getId()).forEach(sub -> mySubs.put(sub.getAssignment().getId(), sub));
        }
        PageResponse<Map<String, Object>> out = PageResponse.from(pageRes, a -> {
            Map<String, Object> m = DtoMapper.assignment(a);
            AssignmentSubmission mine = mySubs.get(a.getId());
            if (mine != null) m.put("mySubmission", DtoMapper.submission(mine));
            return m;
        });
        return ApiResponse.ok(out);
    }

    @PostMapping(value = "/assignments", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('FACULTY','ADMIN')")
    @Transactional
    public ResponseEntity<ApiResponse<Map<String, Object>>> createAssignment(
            @RequestParam String title,
            @RequestParam String description,
            @RequestParam Long subjectId,
            @RequestParam String dueDate,
            @RequestParam(defaultValue = "100") double maxMarks,
            @RequestParam(defaultValue = "true") boolean allowLateSubmission,
            @RequestParam(value = "file", required = false) MultipartFile file) {
        Subject sub = subjectRepository.findById(subjectId).orElseThrow(() -> new ResourceNotFoundException("Subject", subjectId));
        Faculty faculty = resolveFacultyForAction(sub);
        Assignment a = new Assignment();
        a.setTitle(title.trim());
        a.setDescription(description.trim());
        a.setSubject(sub);
        a.setFaculty(faculty);
        a.setDueDate(LocalDateTime.parse(dueDate.length() == 16 ? dueDate + ":00" : dueDate));
        a.setMaxMarks(maxMarks);
        a.setAllowLateSubmission(allowLateSubmission);
        if (file != null && !file.isEmpty()) {
            FileStorageService.StoredFile sf = fileStorageService.store(file, "assignments", FileStorageService.ALL_ALLOWED_EXTENSIONS);
            a.setAttachmentOriginalName(sf.originalName());
            a.setAttachmentStoredName(sf.storedPath());
        }
        a = assignmentRepository.save(a);
        // Notify enrolled students
        for (Enrollment e : enrollmentRepository.findBySubjectIdAndActiveTrue(sub.getId())) {
            notificationService.notifyUser(e.getStudent().getUser(),
                    "New Assignment: " + sub.getCode(),
                    a.getTitle() + " is due on " + a.getDueDate().toLocalDate(),
                    NotificationType.ASSIGNMENT, "assignments");
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Assignment published", DtoMapper.assignment(a)));
    }

    @PutMapping("/assignments/{id}")
    @PreAuthorize("hasAnyRole('FACULTY','ADMIN')")
    public ApiResponse<Map<String, Object>> updateAssignment(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Assignment a = assignmentRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Assignment", id));
        if (!SecurityUtils.isAdmin()) {
            Faculty f = facultyRepository.findByUserId(SecurityUtils.currentUserId()).orElseThrow();
            if (!a.getFaculty().getId().equals(f.getId())) throw new ForbiddenException("You can only edit your own assignments");
        }
        if (body.get("title") != null && !String.valueOf(body.get("title")).isBlank()) a.setTitle(String.valueOf(body.get("title")).trim());
        if (body.get("description") != null && !String.valueOf(body.get("description")).isBlank()) a.setDescription(String.valueOf(body.get("description")).trim());
        if (body.get("subjectId") != null && !String.valueOf(body.get("subjectId")).isBlank()) {
            a.setSubject(subjectRepository.findById(Long.parseLong(String.valueOf(body.get("subjectId"))))
                    .orElseThrow(() -> new ResourceNotFoundException("Subject", body.get("subjectId"))));
        }
        if (body.get("dueDate") != null && !String.valueOf(body.get("dueDate")).isBlank()) {
            String dueDate = String.valueOf(body.get("dueDate"));
            a.setDueDate(LocalDateTime.parse(dueDate.length() == 16 ? dueDate + ":00" : dueDate));
        }
        if (body.get("maxMarks") != null && !String.valueOf(body.get("maxMarks")).isBlank()) a.setMaxMarks(Double.parseDouble(String.valueOf(body.get("maxMarks"))));
        if (body.containsKey("allowLateSubmission")) a.setAllowLateSubmission(Boolean.parseBoolean(String.valueOf(body.get("allowLateSubmission"))));
        if (body.get("status") != null && !String.valueOf(body.get("status")).isBlank()) a.setStatus(AssignmentStatus.valueOf(String.valueOf(body.get("status")).toUpperCase()));
        a = assignmentRepository.save(a);
        return ApiResponse.ok("Assignment updated", DtoMapper.assignment(a));
    }

    @DeleteMapping("/assignments/{id}")
    @PreAuthorize("hasAnyRole('FACULTY','ADMIN')")
    public ApiResponse<Void> deleteAssignment(@PathVariable Long id) {
        Assignment a = assignmentRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Assignment", id));
        if (!SecurityUtils.isAdmin()) {
            Faculty f = facultyRepository.findByUserId(SecurityUtils.currentUserId()).orElseThrow();
            if (!a.getFaculty().getId().equals(f.getId())) throw new ForbiddenException("You can only delete your own assignments");
        }
        assignmentRepository.delete(a);
        return ApiResponse.message("Assignment deleted");
    }

    @GetMapping("/assignments/{id}/attachment")
    public ResponseEntity<Resource> downloadAssignmentAttachment(@PathVariable Long id) {
        Assignment a = assignmentRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Assignment", id));
        if (a.getAttachmentStoredName() == null) throw new ResourceNotFoundException("No attachment for this assignment");
        Resource res = fileStorageService.loadAsResource(a.getAttachmentStoredName());
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(fileStorageService.contentTypeFor(a.getAttachmentStoredName())))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + a.getAttachmentOriginalName() + "\"")
                .body(res);
    }

    @PostMapping(value = "/assignments/{id}/submit", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('STUDENT')")
    @Transactional
    public ApiResponse<Map<String, Object>> submitAssignment(
            @PathVariable Long id,
            @RequestParam(required = false) String submissionText,
            @RequestParam(value = "file", required = false) MultipartFile file) {
        Assignment a = assignmentRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Assignment", id));
        Student s = studentRepository.findByUserId(SecurityUtils.currentUserId()).orElseThrow();
        boolean isLate = LocalDateTime.now().isAfter(a.getDueDate());
        if (isLate && !a.isAllowLateSubmission()) {
            throw new BadRequestException("Submission deadline has passed and late submissions are not allowed");
        }
        AssignmentSubmission sub = submissionRepository.findByAssignmentIdAndStudentId(id, s.getId())
                .orElseGet(AssignmentSubmission::new);
        sub.setAssignment(a);
        sub.setStudent(s);
        sub.setSubmissionText(submissionText);
        sub.setSubmittedAt(Instant.now());
        sub.setLate(isLate);
        sub.setStatus(isLate ? SubmissionStatus.LATE : SubmissionStatus.SUBMITTED);
        if (file != null && !file.isEmpty()) {
            FileStorageService.StoredFile sf = fileStorageService.store(file, "submissions", FileStorageService.ALL_ALLOWED_EXTENSIONS);
            sub.setFileOriginalName(sf.originalName());
            sub.setFileStoredName(sf.storedPath());
            sub.setFileSize(sf.fileSize());
        }
        sub = submissionRepository.save(sub);
        return ApiResponse.ok(isLate ? "Submitted (marked late)" : "Assignment submitted successfully", DtoMapper.submission(sub));
    }

    @GetMapping("/assignments/{id}/submissions")
    @PreAuthorize("hasAnyRole('FACULTY','ADMIN')")
    public ApiResponse<List<Map<String, Object>>> listSubmissions(@PathVariable Long id) {
        return ApiResponse.ok(submissionRepository.findByAssignmentIdOrderBySubmittedAtDesc(id)
                .stream().map(DtoMapper::submission).toList());
    }

    @GetMapping("/submissions/{subId}/download")
    public ResponseEntity<Resource> downloadSubmission(@PathVariable Long subId) {
        AssignmentSubmission sub = submissionRepository.findById(subId).orElseThrow(() -> new ResourceNotFoundException("Submission", subId));
        Long uid = SecurityUtils.currentUserId();
        boolean isOwner = sub.getStudent().getUser().getId().equals(uid);
        if (!isOwner && !SecurityUtils.isAdmin() && !SecurityUtils.isFaculty()) {
            throw new ForbiddenException("Not authorized to download this submission");
        }
        Resource res = fileStorageService.loadAsResource(sub.getFileStoredName());
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(fileStorageService.contentTypeFor(sub.getFileStoredName())))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + sub.getFileOriginalName() + "\"")
                .body(res);
    }

    @PatchMapping("/submissions/{subId}/grade")
    @PreAuthorize("hasAnyRole('FACULTY','ADMIN')")
    @Transactional
    public ApiResponse<Map<String, Object>> gradeSubmission(@PathVariable Long subId, @RequestBody GradeRequest req) {
        AssignmentSubmission sub = submissionRepository.findById(subId).orElseThrow(() -> new ResourceNotFoundException("Submission", subId));
        if (req.marks() < 0 || req.marks() > sub.getAssignment().getMaxMarks()) {
            throw new BadRequestException("Marks must be between 0 and " + sub.getAssignment().getMaxMarks());
        }
        sub.setMarksObtained(req.marks());
        sub.setFeedback(req.feedback());
        sub.setStatus(SubmissionStatus.GRADED);
        sub.setGradedAt(Instant.now());
        facultyRepository.findByUserId(SecurityUtils.currentUserId()).ifPresent(sub::setGradedByFaculty);
        sub = submissionRepository.save(sub);

        notificationService.notifyUser(sub.getStudent().getUser(),
                "Assignment Graded: " + sub.getAssignment().getTitle(),
                "You scored " + req.marks() + "/" + sub.getAssignment().getMaxMarks() + ".",
                NotificationType.ASSIGNMENT, "assignments");
        return ApiResponse.ok("Submission graded", DtoMapper.submission(sub));
    }

    // ---------- EXAMINATIONS & RESULTS ----------
    @GetMapping("/exams")
    public ApiResponse<List<Map<String, Object>>> exams() {
        List<Examination> list = examRepository.findAllByOrderByExamDateAsc();
        Map<Long, ExamResult> myResults = new HashMap<>();
        if (SecurityUtils.isStudent()) {
            Student s = studentRepository.findByUserId(SecurityUtils.currentUserId()).orElseThrow();
            examResultRepository.findByStudentIdOrderByExaminationExamDateDesc(s.getId())
                    .forEach(r -> myResults.put(r.getExamination().getId(), r));
        }
        return ApiResponse.ok(list.stream().map(ex -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", ex.getId());
            m.put("title", ex.getTitle());
            m.put("subjectId", ex.getSubject().getId());
            m.put("subjectCode", ex.getSubject().getCode());
            m.put("subjectName", ex.getSubject().getName());
            m.put("examType", ex.getExamType().name());
            m.put("examDate", ex.getExamDate().toString());
            m.put("startTime", ex.getStartTime() != null ? ex.getStartTime().toString() : null);
            m.put("endTime", ex.getEndTime() != null ? ex.getEndTime().toString() : null);
            m.put("room", ex.getRoom());
            m.put("maxMarks", ex.getMaxMarks());
            m.put("instructions", ex.getInstructions());
            ExamResult r = myResults.get(ex.getId());
            if (r != null) {
                m.put("marksObtained", r.getMarksObtained());
                m.put("grade", r.getGrade());
                m.put("remarks", r.getRemarks());
            }
            return m;
        }).toList());
    }

    @PostMapping("/exams")
    @PreAuthorize("hasAnyRole('FACULTY','ADMIN')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> createExam(@RequestBody Map<String, Object> body) {
        Subject sub = subjectRepository.findById(Long.parseLong(String.valueOf(body.get("subjectId"))))
                .orElseThrow(() -> new ResourceNotFoundException("Subject", body.get("subjectId")));
        Examination ex = new Examination();
        ex.setTitle(String.valueOf(body.get("title")));
        ex.setSubject(sub);
        ex.setClassGroup(sub.getClassGroup());
        ex.setExamType(ExamType.valueOf(String.valueOf(body.getOrDefault("examType", "MIDTERM")).toUpperCase()));
        ex.setExamDate(LocalDate.parse(String.valueOf(body.get("examDate"))));
        if (body.get("startTime") != null && !String.valueOf(body.get("startTime")).isBlank()) ex.setStartTime(LocalTime.parse(String.valueOf(body.get("startTime"))));
        if (body.get("endTime") != null && !String.valueOf(body.get("endTime")).isBlank()) ex.setEndTime(LocalTime.parse(String.valueOf(body.get("endTime"))));
        ex.setRoom(body.get("room") == null ? "TBA" : String.valueOf(body.get("room")));
        ex.setMaxMarks(Double.parseDouble(String.valueOf(body.getOrDefault("maxMarks", 100))));
        ex.setInstructions(body.get("instructions") == null ? null : String.valueOf(body.get("instructions")));
        ex = examRepository.save(ex);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Examination scheduled", Map.of("id", ex.getId())));
    }

    @PutMapping("/exams/{id}")
    @PreAuthorize("hasAnyRole('FACULTY','ADMIN')")
    public ApiResponse<Map<String, Object>> updateExam(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Examination ex = examRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Examination", id));
        if (body.get("title") != null && !String.valueOf(body.get("title")).isBlank()) ex.setTitle(String.valueOf(body.get("title")).trim());
        if (body.get("subjectId") != null && !String.valueOf(body.get("subjectId")).isBlank()) {
            Subject sub = subjectRepository.findById(Long.parseLong(String.valueOf(body.get("subjectId"))))
                    .orElseThrow(() -> new ResourceNotFoundException("Subject", body.get("subjectId")));
            ex.setSubject(sub);
            ex.setClassGroup(sub.getClassGroup());
        }
        if (body.get("examType") != null) ex.setExamType(ExamType.valueOf(String.valueOf(body.get("examType")).toUpperCase()));
        if (body.get("examDate") != null && !String.valueOf(body.get("examDate")).isBlank()) ex.setExamDate(LocalDate.parse(String.valueOf(body.get("examDate"))));
        if (body.containsKey("startTime")) ex.setStartTime(body.get("startTime") != null && !String.valueOf(body.get("startTime")).isBlank() ? LocalTime.parse(String.valueOf(body.get("startTime"))) : null);
        if (body.containsKey("endTime")) ex.setEndTime(body.get("endTime") != null && !String.valueOf(body.get("endTime")).isBlank() ? LocalTime.parse(String.valueOf(body.get("endTime"))) : null);
        if (body.get("room") != null) ex.setRoom(String.valueOf(body.get("room")));
        if (body.get("maxMarks") != null && !String.valueOf(body.get("maxMarks")).isBlank()) ex.setMaxMarks(Double.parseDouble(String.valueOf(body.get("maxMarks"))));
        if (body.containsKey("instructions")) ex.setInstructions(body.get("instructions") == null ? null : String.valueOf(body.get("instructions")));
        examRepository.save(ex);
        return ApiResponse.ok("Examination updated", Map.of("id", ex.getId()));
    }

    @DeleteMapping("/exams/{id}")
    @PreAuthorize("hasAnyRole('FACULTY','ADMIN')")
    public ApiResponse<Void> deleteExam(@PathVariable Long id) {
        examRepository.deleteById(id);
        return ApiResponse.message("Examination deleted");
    }

    @PostMapping("/exams/{examId}/results")
    @PreAuthorize("hasAnyRole('FACULTY','ADMIN')")
    public ApiResponse<Map<String, Object>> saveExamResult(@PathVariable Long examId, @RequestBody Map<String, Object> body) {
        Examination ex = examRepository.findById(examId).orElseThrow(() -> new ResourceNotFoundException("Examination", examId));
        Student st = studentRepository.findById(Long.parseLong(String.valueOf(body.get("studentId"))))
                .orElseThrow(() -> new ResourceNotFoundException("Student", body.get("studentId")));
        double marks = Double.parseDouble(String.valueOf(body.get("marksObtained")));
        ExamResult er = examResultRepository.findByExaminationIdAndStudentId(examId, st.getId()).orElseGet(ExamResult::new);
        er.setExamination(ex);
        er.setStudent(st);
        er.setMarksObtained(marks);
        er.setGrade(computeGrade(marks, ex.getMaxMarks()));
        er.setRemarks(body.get("remarks") == null ? null : String.valueOf(body.get("remarks")));
        examResultRepository.save(er);
        return ApiResponse.ok("Exam result saved", Map.of("id", er.getId(), "grade", er.getGrade()));
    }

    private Faculty resolveFacultyForAction(Subject sub) {
        if (SecurityUtils.isAdmin()) {
            if (sub.getFaculty() != null) return sub.getFaculty();
            return facultyRepository.findAll().stream().findFirst()
                    .orElseThrow(() -> new BadRequestException("No faculty assigned to this subject"));
        }
        Faculty f = facultyRepository.findByUserId(SecurityUtils.currentUserId()).orElseThrow();
        if (sub.getFaculty() != null && !sub.getFaculty().getId().equals(f.getId())) {
            throw new ForbiddenException("You are not assigned to this subject");
        }
        return f;
    }

    private String computeGrade(double marks, double max) {
        double pct = (marks * 100.0) / max;
        if (pct >= 90) return "A+";
        if (pct >= 80) return "A";
        if (pct >= 70) return "B+";
        if (pct >= 60) return "B";
        if (pct >= 50) return "C";
        if (pct >= 40) return "D";
        return "F";
    }

    public record MarkEntryReq(Long studentId, String status, String remarks) {}
    public record MarkAttendanceRequest(Long subjectId, @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate lectureDate,
                                        List<MarkEntryReq> records) {}
    public record GradeRequest(double marks, String feedback) {}
}
