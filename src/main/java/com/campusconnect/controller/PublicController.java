package com.campusconnect.controller;

import com.campusconnect.config.AppProperties;
import com.campusconnect.dto.common.ApiResponse;
import com.campusconnect.entity.ContactMessage;
import com.campusconnect.entity.enums.Enums.Role;
import com.campusconnect.mapper.DtoMapper;
import com.campusconnect.repository.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class PublicController {

    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final CourseRepository courseRepository;
    private final ClassGroupRepository classGroupRepository;
    private final StudyMaterialRepository materialRepository;
    private final EventRepository eventRepository;
    private final BookRepository bookRepository;
    private final ClubRepository clubRepository;
    private final ContactMessageRepository contactMessageRepository;
    private final AppProperties appProperties;

    public PublicController(UserRepository userRepository,
                            DepartmentRepository departmentRepository,
                            CourseRepository courseRepository,
                            ClassGroupRepository classGroupRepository,
                            StudyMaterialRepository materialRepository,
                            EventRepository eventRepository,
                            BookRepository bookRepository,
                            ClubRepository clubRepository,
                            ContactMessageRepository contactMessageRepository,
                            AppProperties appProperties) {
        this.userRepository = userRepository;
        this.departmentRepository = departmentRepository;
        this.courseRepository = courseRepository;
        this.classGroupRepository = classGroupRepository;
        this.materialRepository = materialRepository;
        this.eventRepository = eventRepository;
        this.bookRepository = bookRepository;
        this.clubRepository = clubRepository;
        this.contactMessageRepository = contactMessageRepository;
        this.appProperties = appProperties;
    }

    @GetMapping("/public/stats")
    public ApiResponse<Map<String, Object>> publicStats() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("students", userRepository.countByRole(Role.STUDENT));
        m.put("faculty", userRepository.countByRole(Role.FACULTY));
        m.put("departments", departmentRepository.count());
        m.put("studyMaterials", materialRepository.count());
        m.put("events", eventRepository.count());
        m.put("books", bookRepository.count());
        m.put("clubs", clubRepository.count());
        m.put("demoData", appProperties.getSeed().isEnabled());
        return ApiResponse.ok(m);
    }

    @PostMapping("/public/contact")
    public ResponseEntity<ApiResponse<Map<String, Object>>> submitContact(@Valid @RequestBody ContactRequest req) {
        ContactMessage cm = new ContactMessage();
        cm.setName(req.name().trim());
        cm.setEmail(req.email().trim());
        cm.setSubject(req.subject().trim());
        cm.setMessage(req.message().trim());
        cm = contactMessageRepository.save(cm);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Thank you! Your message has been received by our team.", Map.of("id", cm.getId())));
    }

    @GetMapping("/departments")
    public ApiResponse<List<Map<String, Object>>> departments() {
        return ApiResponse.ok(departmentRepository.findAll().stream().map(DtoMapper::department).toList());
    }

    @GetMapping("/courses")
    public ApiResponse<List<Map<String, Object>>> courses(@RequestParam(required = false) Long departmentId) {
        var list = departmentId != null ? courseRepository.findByDepartmentId(departmentId) : courseRepository.findAll();
        return ApiResponse.ok(list.stream().map(DtoMapper::course).toList());
    }

    @GetMapping("/classes")
    public ApiResponse<List<Map<String, Object>>> classes(@RequestParam(required = false) Long departmentId,
                                                          @RequestParam(required = false) Long courseId) {
        var list = departmentId != null ? classGroupRepository.findByDepartmentId(departmentId)
                : (courseId != null ? classGroupRepository.findByCourseId(courseId) : classGroupRepository.findAll());
        return ApiResponse.ok(list.stream().map(DtoMapper::classGroup).toList());
    }

    public record ContactRequest(@NotBlank String name, @NotBlank @Email String email,
                                 @NotBlank String subject, @NotBlank String message) {}
}
