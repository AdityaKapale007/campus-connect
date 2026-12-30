package com.campusconnect.controller;

import com.campusconnect.dto.common.ApiResponse;
import com.campusconnect.dto.common.PageResponse;
import com.campusconnect.entity.*;
import com.campusconnect.entity.enums.Enums.ListingStatus;
import com.campusconnect.entity.enums.Enums.ReportStatus;
import com.campusconnect.entity.enums.Enums.Role;
import com.campusconnect.exception.BadRequestException;
import com.campusconnect.exception.ConflictException;
import com.campusconnect.exception.ResourceNotFoundException;
import com.campusconnect.mapper.DtoMapper;
import com.campusconnect.repository.*;
import com.campusconnect.security.SecurityUtils;
import com.campusconnect.service.AuditLogService;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.*;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final FacultyRepository facultyRepository;
    private final DepartmentRepository departmentRepository;
    private final CourseRepository courseRepository;
    private final ClassGroupRepository classGroupRepository;
    private final SubjectRepository subjectRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final PlatformSettingRepository settingRepository;
    private final AuditLogRepository auditLogRepository;
    private final ContactMessageRepository contactMessageRepository;
    private final ContentReportRepository reportRepository;
    private final PostRepository postRepository;
    private final MarketplaceListingRepository listingRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService auditLogService;

    public AdminController(UserRepository userRepository, StudentRepository studentRepository,
                           FacultyRepository facultyRepository, DepartmentRepository departmentRepository,
                           CourseRepository courseRepository, ClassGroupRepository classGroupRepository,
                           SubjectRepository subjectRepository, EnrollmentRepository enrollmentRepository,
                           PlatformSettingRepository settingRepository, AuditLogRepository auditLogRepository,
                           ContactMessageRepository contactMessageRepository, ContentReportRepository reportRepository,
                           PostRepository postRepository, MarketplaceListingRepository listingRepository,
                           PasswordEncoder passwordEncoder, AuditLogService auditLogService) {
        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
        this.facultyRepository = facultyRepository;
        this.departmentRepository = departmentRepository;
        this.courseRepository = courseRepository;
        this.classGroupRepository = classGroupRepository;
        this.subjectRepository = subjectRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.settingRepository = settingRepository;
        this.auditLogRepository = auditLogRepository;
        this.contactMessageRepository = contactMessageRepository;
        this.reportRepository = reportRepository;
        this.postRepository = postRepository;
        this.listingRepository = listingRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditLogService = auditLogService;
    }

    // ---------- STUDENTS ----------
    @GetMapping("/students")
    public ApiResponse<PageResponse<Map<String, Object>>> listStudents(
            @RequestParam(required = false) Long deptId,
            @RequestParam(required = false) Long classId,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        String cleanQ = (q == null || q.isBlank()) ? null : q.trim();
        return ApiResponse.ok(PageResponse.from(
                studentRepository.search(deptId, classId, cleanQ, PageRequest.of(page, size)),
                DtoMapper::student));
    }

    @PostMapping("/students")
    @Transactional
    public ResponseEntity<ApiResponse<Map<String, Object>>> createStudent(@RequestBody Map<String, Object> body) {
        String email = reqStr(body, "email").toLowerCase(Locale.ROOT);
        String roll = reqStr(body, "rollNumber").toUpperCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(email)) throw new ConflictException("Email already exists");
        if (studentRepository.existsByRollNumberIgnoreCase(roll)) throw new ConflictException("Roll number already exists");

        User u = new User();
        u.setFullName(reqStr(body, "fullName"));
        u.setEmail(email);
        u.setPhone(optStr(body, "phone"));
        u.setPasswordHash(passwordEncoder.encode(reqStr(body, "password")));
        u.setRole(Role.STUDENT);
        u.setActive(true);
        u = userRepository.save(u);

        Student s = new Student();
        s.setUser(u);
        s.setRollNumber(roll);
        assignStudentRefs(s, body);
        s = studentRepository.save(s);

        if (s.getClassGroup() != null) {
            for (Subject sub : subjectRepository.findByClassGroupId(s.getClassGroup().getId())) {
                Enrollment en = new Enrollment();
                en.setStudent(s);
                en.setSubject(sub);
                en.setAcademicYear(s.getAcademicYear());
                enrollmentRepository.save(en);
            }
        }
        auditLogService.log("CREATE_STUDENT", "Student", s.getId(), "Created student " + roll);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Student created", DtoMapper.student(s)));
    }

    @PutMapping("/students/{id}")
    @Transactional
    public ApiResponse<Map<String, Object>> updateStudent(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Student s = studentRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Student", id));
        User u = s.getUser();
        if (body.containsKey("fullName") && optStr(body, "fullName") != null) u.setFullName(optStr(body, "fullName"));
        if (body.containsKey("phone")) u.setPhone(optStr(body, "phone"));
        if (body.containsKey("active")) u.setActive(Boolean.parseBoolean(String.valueOf(body.get("active"))));
        userRepository.save(u);
        assignStudentRefs(s, body);
        studentRepository.save(s);
        auditLogService.log("UPDATE_STUDENT", "Student", id, "Updated student " + s.getRollNumber());
        return ApiResponse.ok("Student updated", DtoMapper.student(s));
    }

    // ---------- FACULTY ----------
    @GetMapping("/faculty")
    public ApiResponse<PageResponse<Map<String, Object>>> listFaculty(
            @RequestParam(required = false) Long deptId,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        String cleanQ = (q == null || q.isBlank()) ? null : q.trim();
        return ApiResponse.ok(PageResponse.from(
                facultyRepository.search(deptId, cleanQ, PageRequest.of(page, size)),
                DtoMapper::faculty));
    }

    @PostMapping("/faculty")
    @Transactional
    public ResponseEntity<ApiResponse<Map<String, Object>>> createFaculty(@RequestBody Map<String, Object> body) {
        String email = reqStr(body, "email").toLowerCase(Locale.ROOT);
        String empId = reqStr(body, "employeeId").toUpperCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(email)) throw new ConflictException("Email already exists");
        if (facultyRepository.existsByEmployeeIdIgnoreCase(empId)) throw new ConflictException("Employee ID already exists");

        User u = new User();
        u.setFullName(reqStr(body, "fullName"));
        u.setEmail(email);
        u.setPhone(optStr(body, "phone"));
        u.setPasswordHash(passwordEncoder.encode(reqStr(body, "password")));
        u.setRole(Role.FACULTY);
        u.setActive(true);
        u = userRepository.save(u);

        Faculty f = new Faculty();
        f.setUser(u);
        f.setEmployeeId(empId);
        if (optLong(body, "departmentId") != null) {
            f.setDepartment(departmentRepository.findById(optLong(body, "departmentId")).orElse(null));
        }
        f.setDesignation(optStr(body, "designation"));
        f.setSpecialization(optStr(body, "specialization"));
        f.setQualification(optStr(body, "qualification"));
        f.setOfficeRoom(optStr(body, "officeRoom"));
        f.setOfficeHours(optStr(body, "officeHours"));
        f = facultyRepository.save(f);
        auditLogService.log("CREATE_FACULTY", "Faculty", f.getId(), "Created faculty " + empId);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Faculty account created", DtoMapper.faculty(f)));
    }

    @PutMapping("/faculty/{id}")
    @Transactional
    public ApiResponse<Map<String, Object>> updateFaculty(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Faculty f = facultyRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Faculty", id));
        User u = f.getUser();
        if (optStr(body, "fullName") != null) u.setFullName(optStr(body, "fullName"));
        if (body.containsKey("phone")) u.setPhone(optStr(body, "phone"));
        if (body.containsKey("active")) u.setActive(Boolean.parseBoolean(String.valueOf(body.get("active"))));
        userRepository.save(u);
        if (optLong(body, "departmentId") != null) {
            f.setDepartment(departmentRepository.findById(optLong(body, "departmentId")).orElse(null));
        }
        if (body.containsKey("designation")) f.setDesignation(optStr(body, "designation"));
        if (body.containsKey("specialization")) f.setSpecialization(optStr(body, "specialization"));
        if (body.containsKey("qualification")) f.setQualification(optStr(body, "qualification"));
        if (body.containsKey("officeRoom")) f.setOfficeRoom(optStr(body, "officeRoom"));
        if (body.containsKey("officeHours")) f.setOfficeHours(optStr(body, "officeHours"));
        facultyRepository.save(f);
        auditLogService.log("UPDATE_FACULTY", "Faculty", id, "Updated faculty " + f.getEmployeeId());
        return ApiResponse.ok("Faculty updated", DtoMapper.faculty(f));
    }

    @PatchMapping("/users/{userId}/status")
    public ApiResponse<Map<String, Object>> toggleUserStatus(@PathVariable Long userId, @RequestBody Map<String, Boolean> body) {
        User u = userRepository.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User", userId));
        if (userId.equals(SecurityUtils.currentUserId()) && Boolean.FALSE.equals(body.get("active"))) {
            throw new BadRequestException("You cannot deactivate your own admin account");
        }
        u.setActive(Boolean.TRUE.equals(body.get("active")));
        userRepository.save(u);
        auditLogService.log("USER_STATUS_CHANGE", "User", userId, "Active=" + u.isActive());
        return ApiResponse.ok("Account status updated", DtoMapper.user(u));
    }

    // ---------- DEPARTMENTS ----------
    @PostMapping("/departments")
    public ResponseEntity<ApiResponse<Map<String, Object>>> createDept(@RequestBody Map<String, Object> body) {
        String code = reqStr(body, "code").toUpperCase(Locale.ROOT);
        if (departmentRepository.existsByCodeIgnoreCase(code)) throw new ConflictException("Department code exists");
        Department d = new Department();
        d.setCode(code);
        d.setName(reqStr(body, "name"));
        d.setDescription(optStr(body, "description"));
        d.setHeadOfDepartment(optStr(body, "headOfDepartment"));
        d = departmentRepository.save(d);
        auditLogService.log("CREATE_DEPARTMENT", "Department", d.getId(), d.getCode());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Department created", DtoMapper.department(d)));
    }

    @PutMapping("/departments/{id}")
    public ApiResponse<Map<String, Object>> updateDept(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Department d = departmentRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Department", id));
        if (optStr(body, "code") != null) {
            String code = optStr(body, "code").toUpperCase(Locale.ROOT);
            if (!code.equalsIgnoreCase(d.getCode()) && departmentRepository.existsByCodeIgnoreCase(code)) {
                throw new ConflictException("Department code already exists");
            }
            d.setCode(code);
        }
        if (optStr(body, "name") != null) d.setName(optStr(body, "name"));
        if (body.containsKey("headOfDepartment")) d.setHeadOfDepartment(optStr(body, "headOfDepartment"));
        if (body.containsKey("description")) d.setDescription(optStr(body, "description"));
        if (body.containsKey("active")) d.setActive(Boolean.parseBoolean(String.valueOf(body.get("active"))));
        d = departmentRepository.save(d);
        auditLogService.log("UPDATE_DEPARTMENT", "Department", d.getId(), d.getCode());
        return ApiResponse.ok("Department updated", DtoMapper.department(d));
    }

    @DeleteMapping("/departments/{id}")
    public ApiResponse<Void> deleteDept(@PathVariable Long id) {
        departmentRepository.deleteById(id);
        auditLogService.log("DELETE_DEPARTMENT", "Department", id, "Deleted department");
        return ApiResponse.message("Department deleted");
    }

    // ---------- COURSES ----------
    @PostMapping("/courses")
    public ResponseEntity<ApiResponse<Map<String, Object>>> createCourse(@RequestBody Map<String, Object> body) {
        String code = reqStr(body, "code").toUpperCase(Locale.ROOT);
        if (courseRepository.existsByCodeIgnoreCase(code)) throw new ConflictException("Course code exists");
        Department d = departmentRepository.findById(reqLong(body, "departmentId"))
                .orElseThrow(() -> new ResourceNotFoundException("Department", body.get("departmentId")));
        Course c = new Course();
        c.setCode(code);
        c.setName(reqStr(body, "name"));
        c.setDepartment(d);
        c.setDurationYears(optInt(body, "durationYears", 4));
        c.setTotalSemesters(optInt(body, "totalSemesters", 8));
        c.setDescription(optStr(body, "description"));
        c = courseRepository.save(c);
        auditLogService.log("CREATE_COURSE", "Course", c.getId(), c.getCode());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Course created", DtoMapper.course(c)));
    }

    @PutMapping("/courses/{id}")
    public ApiResponse<Map<String, Object>> updateCourse(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Course c = courseRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Course", id));
        if (optStr(body, "code") != null) {
            String code = optStr(body, "code").toUpperCase(Locale.ROOT);
            if (!code.equalsIgnoreCase(c.getCode()) && courseRepository.existsByCodeIgnoreCase(code)) {
                throw new ConflictException("Course code already exists");
            }
            c.setCode(code);
        }
        if (optStr(body, "name") != null) c.setName(optStr(body, "name"));
        if (optLong(body, "departmentId") != null) {
            c.setDepartment(departmentRepository.findById(optLong(body, "departmentId"))
                    .orElseThrow(() -> new ResourceNotFoundException("Department", body.get("departmentId"))));
        }
        if (body.get("durationYears") != null && !String.valueOf(body.get("durationYears")).isBlank()) {
            c.setDurationYears(optInt(body, "durationYears", c.getDurationYears()));
        }
        if (body.get("totalSemesters") != null && !String.valueOf(body.get("totalSemesters")).isBlank()) {
            c.setTotalSemesters(optInt(body, "totalSemesters", c.getTotalSemesters()));
        }
        if (body.containsKey("description")) c.setDescription(optStr(body, "description"));
        if (body.containsKey("active")) c.setActive(Boolean.parseBoolean(String.valueOf(body.get("active"))));
        c = courseRepository.save(c);
        auditLogService.log("UPDATE_COURSE", "Course", c.getId(), c.getCode());
        return ApiResponse.ok("Course updated", DtoMapper.course(c));
    }

    @DeleteMapping("/courses/{id}")
    public ApiResponse<Void> deleteCourse(@PathVariable Long id) {
        courseRepository.deleteById(id);
        auditLogService.log("DELETE_COURSE", "Course", id, "Deleted course");
        return ApiResponse.message("Course deleted");
    }

    // ---------- CLASSES ----------
    @PostMapping("/classes")
    public ResponseEntity<ApiResponse<Map<String, Object>>> createClass(@RequestBody Map<String, Object> body) {
        Course course = courseRepository.findById(reqLong(body, "courseId"))
                .orElseThrow(() -> new ResourceNotFoundException("Course", body.get("courseId")));
        ClassGroup cg = new ClassGroup();
        cg.setCourse(course);
        cg.setDepartment(course.getDepartment());
        cg.setName(reqStr(body, "name"));
        cg.setAcademicYear(reqStr(body, "academicYear"));
        cg.setSemester(optInt(body, "semester", 1));
        cg.setSection(optStr(body, "section"));
        cg.setClassroom(optStr(body, "classroom"));
        cg = classGroupRepository.save(cg);
        auditLogService.log("CREATE_CLASS", "ClassGroup", cg.getId(), cg.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Class created", DtoMapper.classGroup(cg)));
    }

    @PutMapping("/classes/{id}")
    public ApiResponse<Map<String, Object>> updateClass(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        ClassGroup cg = classGroupRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Class", id));
        if (optLong(body, "courseId") != null) {
            Course course = courseRepository.findById(optLong(body, "courseId"))
                    .orElseThrow(() -> new ResourceNotFoundException("Course", body.get("courseId")));
            cg.setCourse(course);
            cg.setDepartment(course.getDepartment());
        }
        if (optStr(body, "name") != null) cg.setName(optStr(body, "name"));
        if (optStr(body, "academicYear") != null) cg.setAcademicYear(optStr(body, "academicYear"));
        if (body.get("semester") != null && !String.valueOf(body.get("semester")).isBlank()) {
            cg.setSemester(optInt(body, "semester", cg.getSemester()));
        }
        if (body.containsKey("section")) cg.setSection(optStr(body, "section"));
        if (body.containsKey("classroom")) cg.setClassroom(optStr(body, "classroom"));
        if (body.containsKey("active")) cg.setActive(Boolean.parseBoolean(String.valueOf(body.get("active"))));
        cg = classGroupRepository.save(cg);
        auditLogService.log("UPDATE_CLASS", "ClassGroup", cg.getId(), cg.getName());
        return ApiResponse.ok("Class updated", DtoMapper.classGroup(cg));
    }

    @DeleteMapping("/classes/{id}")
    public ApiResponse<Void> deleteClass(@PathVariable Long id) {
        classGroupRepository.deleteById(id);
        auditLogService.log("DELETE_CLASS", "ClassGroup", id, "Deleted class");
        return ApiResponse.message("Class deleted");
    }

    // ---------- SUBJECTS & ENROLLMENTS ----------
    @GetMapping("/subjects")
    public ApiResponse<List<Map<String, Object>>> listSubjects() {
        return ApiResponse.ok(subjectRepository.findAll().stream().map(DtoMapper::subject).toList());
    }

    @PostMapping("/subjects")
    public ResponseEntity<ApiResponse<Map<String, Object>>> createSubject(@RequestBody Map<String, Object> body) {
        String code = reqStr(body, "code").toUpperCase(Locale.ROOT);
        if (subjectRepository.existsByCodeIgnoreCase(code)) throw new ConflictException("Subject code already exists");
        Department d = departmentRepository.findById(reqLong(body, "departmentId"))
                .orElseThrow(() -> new ResourceNotFoundException("Department", body.get("departmentId")));
        Subject s = new Subject();
        s.setCode(code);
        s.setName(reqStr(body, "name"));
        s.setDepartment(d);
        s.setSemester(optInt(body, "semester", 1));
        s.setCredits(optInt(body, "credits", 3));
        s.setDescription(optStr(body, "description"));
        if (optLong(body, "courseId") != null) s.setCourse(courseRepository.findById(optLong(body, "courseId")).orElse(null));
        if (optLong(body, "classId") != null) s.setClassGroup(classGroupRepository.findById(optLong(body, "classId")).orElse(null));
        if (optLong(body, "facultyId") != null) s.setFaculty(facultyRepository.findById(optLong(body, "facultyId")).orElse(null));
        if (body.get("minAttendancePercentage") != null) {
            s.setMinAttendancePercentage(Double.parseDouble(String.valueOf(body.get("minAttendancePercentage"))));
        }
        s = subjectRepository.save(s);
        auditLogService.log("CREATE_SUBJECT", "Subject", s.getId(), s.getCode());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Subject created", DtoMapper.subject(s)));
    }

    @PutMapping("/subjects/{id}")
    public ApiResponse<Map<String, Object>> updateSubject(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Subject s = subjectRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Subject", id));
        if (optStr(body, "code") != null) {
            String code = optStr(body, "code").toUpperCase(Locale.ROOT);
            if (!code.equalsIgnoreCase(s.getCode()) && subjectRepository.existsByCodeIgnoreCase(code)) {
                throw new ConflictException("Subject code already exists");
            }
            s.setCode(code);
        }
        if (optStr(body, "name") != null) s.setName(optStr(body, "name"));
        if (optLong(body, "departmentId") != null) {
            s.setDepartment(departmentRepository.findById(optLong(body, "departmentId"))
                    .orElseThrow(() -> new ResourceNotFoundException("Department", body.get("departmentId"))));
        }
        if (body.containsKey("courseId")) s.setCourse(optLong(body, "courseId") != null ? courseRepository.findById(optLong(body, "courseId")).orElse(null) : null);
        if (body.containsKey("classId")) s.setClassGroup(optLong(body, "classId") != null ? classGroupRepository.findById(optLong(body, "classId")).orElse(null) : null);
        if (body.containsKey("facultyId")) s.setFaculty(optLong(body, "facultyId") != null ? facultyRepository.findById(optLong(body, "facultyId")).orElse(null) : null);
        if (body.get("semester") != null && !String.valueOf(body.get("semester")).isBlank()) s.setSemester(optInt(body, "semester", s.getSemester()));
        if (body.get("credits") != null && !String.valueOf(body.get("credits")).isBlank()) s.setCredits(optInt(body, "credits", s.getCredits()));
        if (body.containsKey("description")) s.setDescription(optStr(body, "description"));
        if (body.get("minAttendancePercentage") != null && !String.valueOf(body.get("minAttendancePercentage")).isBlank()) {
            s.setMinAttendancePercentage(Double.parseDouble(String.valueOf(body.get("minAttendancePercentage"))));
        }
        s = subjectRepository.save(s);
        auditLogService.log("UPDATE_SUBJECT", "Subject", s.getId(), s.getCode());
        return ApiResponse.ok("Subject updated", DtoMapper.subject(s));
    }

    @DeleteMapping("/subjects/{id}")
    public ApiResponse<Void> deleteSubject(@PathVariable Long id) {
        subjectRepository.deleteById(id);
        auditLogService.log("DELETE_SUBJECT", "Subject", id, "Deleted subject");
        return ApiResponse.message("Subject deleted");
    }

    @PutMapping("/subjects/{id}/assign-faculty")
    public ApiResponse<Map<String, Object>> assignFaculty(@PathVariable Long id, @RequestBody Map<String, Long> body) {
        Subject s = subjectRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Subject", id));
        Faculty f = facultyRepository.findById(body.get("facultyId"))
                .orElseThrow(() -> new ResourceNotFoundException("Faculty", body.get("facultyId")));
        s.setFaculty(f);
        subjectRepository.save(s);
        auditLogService.log("ASSIGN_FACULTY", "Subject", id, "Assigned faculty " + f.getEmployeeId());
        return ApiResponse.ok("Faculty assigned to subject", DtoMapper.subject(s));
    }

    @PostMapping("/enrollments")
    public ResponseEntity<ApiResponse<Map<String, Object>>> enroll(@RequestBody Map<String, Object> body) {
        Student st = studentRepository.findById(reqLong(body, "studentId"))
                .orElseThrow(() -> new ResourceNotFoundException("Student", body.get("studentId")));
        Subject sub = subjectRepository.findById(reqLong(body, "subjectId"))
                .orElseThrow(() -> new ResourceNotFoundException("Subject", body.get("subjectId")));
        Enrollment en = enrollmentRepository.findByStudentIdAndSubjectId(st.getId(), sub.getId()).orElseGet(Enrollment::new);
        en.setStudent(st);
        en.setSubject(sub);
        en.setAcademicYear(optStr(body, "academicYear") != null ? optStr(body, "academicYear") : st.getAcademicYear());
        en.setActive(true);
        enrollmentRepository.save(en);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Student enrolled", Map.of("id", en.getId())));
    }

    // ---------- MODERATION ----------
    @GetMapping("/reports")
    public ApiResponse<List<Map<String, Object>>> contentReports() {
        return ApiResponse.ok(reportRepository.findAllByOrderByCreatedAtDesc().stream().map(r -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r.getId());
            m.put("reporterName", r.getReporter().getFullName());
            m.put("targetType", r.getTargetType());
            m.put("targetId", r.getTargetId());
            m.put("reason", r.getReason());
            m.put("status", r.getStatus().name());
            m.put("resolutionNote", r.getResolutionNote());
            m.put("createdAt", r.getCreatedAt());
            return m;
        }).toList());
    }

    @PatchMapping("/reports/{id}")
    @Transactional
    public ApiResponse<Map<String, Object>> resolveReport(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        ContentReport r = reportRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Report", id));
        String statusStr = reqStr(body, "status").toUpperCase(Locale.ROOT);
        r.setStatus(ReportStatus.valueOf(statusStr));
        r.setResolutionNote(optStr(body, "resolutionNote"));
        r.setResolvedBy(userRepository.findById(SecurityUtils.currentUserId()).orElse(null));
        reportRepository.save(r);

        boolean removeTarget = Boolean.parseBoolean(String.valueOf(body.getOrDefault("removeTarget", false)));
        if (removeTarget) {
            if ("POST".equalsIgnoreCase(r.getTargetType())) {
                postRepository.findById(r.getTargetId()).ifPresent(p -> { p.setHidden(true); postRepository.save(p); });
            } else if ("LISTING".equalsIgnoreCase(r.getTargetType())) {
                listingRepository.findById(r.getTargetId()).ifPresent(l -> { l.setStatus(ListingStatus.REMOVED); listingRepository.save(l); });
            }
        }
        auditLogService.log("MODERATE_REPORT", "ContentReport", id, "Status=" + r.getStatus() + " removed=" + removeTarget);
        return ApiResponse.ok("Report updated", Map.of("id", r.getId(), "status", r.getStatus().name()));
    }

    // ---------- SETTINGS ----------
    @GetMapping("/settings")
    public ApiResponse<List<PlatformSetting>> getSettings() {
        return ApiResponse.ok(settingRepository.findAll());
    }

    @PutMapping("/settings")
    public ApiResponse<PlatformSetting> saveSetting(@RequestBody Map<String, String> body) {
        String key = reqStr(new HashMap<>(body), "settingKey");
        PlatformSetting ps = settingRepository.findBySettingKey(key)
                .orElseGet(() -> new PlatformSetting(key, "", null));
        ps.setSettingValue(body.getOrDefault("settingValue", ""));
        if (body.containsKey("description")) ps.setDescription(body.get("description"));
        ps = settingRepository.save(ps);
        auditLogService.log("UPDATE_SETTING", "PlatformSetting", key, "Value=" + ps.getSettingValue());
        return ApiResponse.ok("Setting saved", ps);
    }

    // ---------- AUDIT LOGS & CONTACT MESSAGES ----------
    @GetMapping("/audit-logs")
    public ApiResponse<PageResponse<AuditLog>> auditLogs(@RequestParam(defaultValue = "0") int page,
                                                         @RequestParam(defaultValue = "25") int size) {
        return ApiResponse.ok(PageResponse.of(auditLogRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(page, size))));
    }

    @GetMapping("/contact-messages")
    public ApiResponse<List<ContactMessage>> contactMessages() {
        return ApiResponse.ok(contactMessageRepository.findAllByOrderByCreatedAtDesc());
    }

    @PatchMapping("/contact-messages/{id}/resolve")
    public ApiResponse<ContactMessage> resolveContact(@PathVariable Long id) {
        ContactMessage cm = contactMessageRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("ContactMessage", id));
        cm.setResolved(true);
        return ApiResponse.ok("Marked resolved", contactMessageRepository.save(cm));
    }

    // ---------- HELPERS ----------
    private void assignStudentRefs(Student s, Map<String, Object> body) {
        if (optLong(body, "departmentId") != null) s.setDepartment(departmentRepository.findById(optLong(body, "departmentId")).orElse(null));
        if (optLong(body, "courseId") != null) s.setCourse(courseRepository.findById(optLong(body, "courseId")).orElse(null));
        if (optLong(body, "classId") != null) s.setClassGroup(classGroupRepository.findById(optLong(body, "classId")).orElse(null));
        if (body.get("currentSemester") != null) s.setCurrentSemester(optInt(body, "currentSemester", 1));
        if (optStr(body, "academicYear") != null) s.setAcademicYear(optStr(body, "academicYear"));
        if (body.get("cgpa") != null && !String.valueOf(body.get("cgpa")).isBlank()) {
            s.setCgpa(new BigDecimal(String.valueOf(body.get("cgpa"))));
        }
    }

    private String reqStr(Map<String, Object> m, String k) {
        Object v = m.get(k);
        if (v == null || String.valueOf(v).isBlank()) throw new BadRequestException("Field '" + k + "' is required");
        return String.valueOf(v).trim();
    }

    private String optStr(Map<String, Object> m, String k) {
        Object v = m.get(k);
        return (v == null || String.valueOf(v).isBlank()) ? null : String.valueOf(v).trim();
    }

    private Long reqLong(Map<String, Object> m, String k) {
        Long val = optLong(m, k);
        if (val == null) throw new BadRequestException("Field '" + k + "' is required");
        return val;
    }

    private Long optLong(Map<String, Object> m, String k) {
        Object v = m.get(k);
        if (v == null || String.valueOf(v).isBlank()) return null;
        return Long.parseLong(String.valueOf(v));
    }

    private int optInt(Map<String, Object> m, String k, int def) {
        Object v = m.get(k);
        if (v == null || String.valueOf(v).isBlank()) return def;
        return Integer.parseInt(String.valueOf(v));
    }
}
