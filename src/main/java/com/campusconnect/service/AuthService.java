package com.campusconnect.service;

import com.campusconnect.entity.*;
import com.campusconnect.entity.enums.Enums.NotificationType;
import com.campusconnect.entity.enums.Enums.Role;
import com.campusconnect.exception.BadRequestException;
import com.campusconnect.exception.ConflictException;
import com.campusconnect.exception.ForbiddenException;
import com.campusconnect.exception.ResourceNotFoundException;
import com.campusconnect.mapper.DtoMapper;
import com.campusconnect.repository.*;
import com.campusconnect.security.CustomUserDetails;
import com.campusconnect.security.JwtTokenProvider;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final FacultyRepository facultyRepository;
    private final AdministratorRepository adminRepository;
    private final DepartmentRepository departmentRepository;
    private final CourseRepository courseRepository;
    private final ClassGroupRepository classGroupRepository;
    private final SubjectRepository subjectRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final PasswordResetTokenRepository resetTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider jwtTokenProvider;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;

    public AuthService(UserRepository userRepository,
                       StudentRepository studentRepository,
                       FacultyRepository facultyRepository,
                       AdministratorRepository adminRepository,
                       DepartmentRepository departmentRepository,
                       CourseRepository courseRepository,
                       ClassGroupRepository classGroupRepository,
                       SubjectRepository subjectRepository,
                       EnrollmentRepository enrollmentRepository,
                       PasswordResetTokenRepository resetTokenRepository,
                       PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager,
                       JwtTokenProvider jwtTokenProvider,
                       AuditLogService auditLogService,
                       NotificationService notificationService) {
        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
        this.facultyRepository = facultyRepository;
        this.adminRepository = adminRepository;
        this.departmentRepository = departmentRepository;
        this.courseRepository = courseRepository;
        this.classGroupRepository = classGroupRepository;
        this.subjectRepository = subjectRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.resetTokenRepository = resetTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtTokenProvider = jwtTokenProvider;
        this.auditLogService = auditLogService;
        this.notificationService = notificationService;
    }

    @Transactional
    public Map<String, Object> registerStudent(String fullName, String email, String password, String phone,
                                               String rollNumber, Long departmentId, Long courseId, Long classId,
                                               Integer semester) {
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("An account with this email already exists");
        }
        if (studentRepository.existsByRollNumberIgnoreCase(rollNumber)) {
            throw new ConflictException("A student with this roll number is already registered");
        }

        User user = new User();
        user.setFullName(fullName.trim());
        user.setEmail(email.trim().toLowerCase(Locale.ROOT));
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setPhone(phone);
        user.setRole(Role.STUDENT);
        user.setActive(true);
        user = userRepository.save(user);

        Student student = new Student();
        student.setUser(user);
        student.setRollNumber(rollNumber.trim().toUpperCase(Locale.ROOT));
        if (departmentId != null) {
            student.setDepartment(departmentRepository.findById(departmentId).orElse(null));
        }
        if (courseId != null) {
            student.setCourse(courseRepository.findById(courseId).orElse(null));
        }
        if (classId != null) {
            ClassGroup cg = classGroupRepository.findById(classId).orElse(null);
            student.setClassGroup(cg);
            if (cg != null) {
                student.setCurrentSemester(cg.getSemester());
                student.setAcademicYear(cg.getAcademicYear());
                if (student.getDepartment() == null) student.setDepartment(cg.getDepartment());
                if (student.getCourse() == null) student.setCourse(cg.getCourse());
            }
        }
        if (semester != null && semester > 0) {
            student.setCurrentSemester(semester);
        }
        student.setAdmissionYear(Calendar.getInstance().get(Calendar.YEAR));
        student = studentRepository.save(student);

        // Auto-enroll into subjects belonging to the chosen class
        if (student.getClassGroup() != null) {
            for (Subject sub : subjectRepository.findByClassGroupId(student.getClassGroup().getId())) {
                Enrollment en = new Enrollment();
                en.setStudent(student);
                en.setSubject(sub);
                en.setAcademicYear(student.getAcademicYear());
                enrollmentRepository.save(en);
            }
        }

        notificationService.notifyUser(user, "Welcome to CampusConnect!",
                "Your student account (" + student.getRollNumber() + ") is ready. Explore attendance, timetable, events, and community.",
                NotificationType.SYSTEM, "dashboard");
        auditLogService.log("STUDENT_REGISTER", "Student", student.getId(), "Self-registered: " + user.getEmail());

        CustomUserDetails cud = new CustomUserDetails(user.getId(), user.getEmail(), user.getPasswordHash(),
                user.getFullName(), user.getRole(), user.isActive());
        return buildAuthResponse(cud, user);
    }

    @Transactional
    public Map<String, Object> login(String email, String password, Role requiredRole) {
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email.trim().toLowerCase(Locale.ROOT), password)
        );
        CustomUserDetails cud = (CustomUserDetails) auth.getPrincipal();
        if (requiredRole != null && cud.getRole() != requiredRole) {
            throw new ForbiddenException("This portal requires a " + requiredRole.name() + " account");
        }
        User user = userRepository.findById(cud.getId()).orElseThrow();
        user.setLastLoginAt(Instant.now());
        userRepository.save(user);
        auditLogService.log("LOGIN", "User", user.getId(), "Logged in as " + user.getRole());
        return buildAuthResponse(cud, user);
    }

    @Transactional
    public Map<String, Object> createPasswordResetToken(String email) {
        Map<String, Object> res = new LinkedHashMap<>();
        Optional<User> opt = userRepository.findByEmailIgnoreCase(email.trim());
        res.put("message", "If an account exists with this email, a password reset instruction has been generated.");
        if (opt.isPresent()) {
            User user = opt.get();
            PasswordResetToken prt = new PasswordResetToken();
            prt.setUser(user);
            prt.setToken(UUID.randomUUID().toString().replace("-", ""));
            prt.setExpiresAt(Instant.now().plus(1, ChronoUnit.HOURS));
            resetTokenRepository.save(prt);
            // Token is stored securely in DB with 1-hour expiry.
            // Configure an SMTP mail sender in production to deliver the reset link instead of exposing the token via API.
            auditLogService.log("PASSWORD_RESET_REQUEST", "User", user.getId(), "Reset token generated");
        }
        return res;
    }

    @Transactional
    public void resetPassword(String token, String newPassword) {
        PasswordResetToken prt = resetTokenRepository.findByToken(token)
                .orElseThrow(() -> new BadRequestException("Invalid or expired password reset token"));
        if (prt.isUsed() || prt.getExpiresAt().isBefore(Instant.now())) {
            throw new BadRequestException("This password reset token has expired or already been used");
        }
        User user = prt.getUser();
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        prt.setUsed(true);
        resetTokenRepository.save(prt);
        auditLogService.log("PASSWORD_RESET_COMPLETE", "User", user.getId(), "Password updated via reset token");
    }

    @Transactional
    public void changePassword(Long userId, String currentPassword, String newPassword) {
        User user = userRepository.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User", userId));
        if (!passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            throw new BadRequestException("Current password is incorrect");
        }
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        auditLogService.log("PASSWORD_CHANGE", "User", userId, "Password changed by user");
    }

    public Map<String, Object> buildProfile(Long userId) {
        User user = userRepository.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User", userId));
        Map<String, Object> profile = DtoMapper.user(user);
        if (user.getRole() == Role.STUDENT) {
            studentRepository.findByUserId(userId).ifPresent(s -> profile.put("student", DtoMapper.student(s)));
        } else if (user.getRole() == Role.FACULTY) {
            facultyRepository.findByUserId(userId).ifPresent(f -> profile.put("faculty", DtoMapper.faculty(f)));
        } else if (user.getRole() == Role.ADMIN) {
            adminRepository.findByUserId(userId).ifPresent(a -> {
                Map<String, Object> am = new LinkedHashMap<>();
                am.put("id", a.getId());
                am.put("adminCode", a.getAdminCode());
                am.put("designation", a.getDesignation());
                am.put("officeLocation", a.getOfficeLocation());
                profile.put("admin", am);
            });
        }
        return profile;
    }

    private Map<String, Object> buildAuthResponse(CustomUserDetails cud, User user) {
        String accessToken = jwtTokenProvider.generateAccessToken(cud);
        String refreshToken = jwtTokenProvider.generateRefreshToken(cud);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("accessToken", accessToken);
        out.put("refreshToken", refreshToken);
        out.put("tokenType", "Bearer");
        out.put("expiresInMs", jwtTokenProvider.getExpirationMs());
        out.put("user", buildProfile(user.getId()));
        return out;
    }
}
