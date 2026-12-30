package com.campusconnect.controller;

import com.campusconnect.dto.common.ApiResponse;
import com.campusconnect.entity.Faculty;
import com.campusconnect.entity.Student;
import com.campusconnect.entity.User;
import com.campusconnect.exception.ResourceNotFoundException;
import com.campusconnect.mapper.DtoMapper;
import com.campusconnect.repository.FacultyRepository;
import com.campusconnect.repository.StudentRepository;
import com.campusconnect.repository.UserRepository;
import com.campusconnect.security.SecurityUtils;
import com.campusconnect.service.AuthService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/profile")
public class ProfileController {

    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final FacultyRepository facultyRepository;
    private final AuthService authService;

    public ProfileController(UserRepository userRepository,
                             StudentRepository studentRepository,
                             FacultyRepository facultyRepository,
                             AuthService authService) {
        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
        this.facultyRepository = facultyRepository;
        this.authService = authService;
    }

    @GetMapping
    public ApiResponse<Map<String, Object>> getProfile() {
        return ApiResponse.ok(authService.buildProfile(SecurityUtils.currentUserId()));
    }

    @PutMapping
    public ApiResponse<Map<String, Object>> updateProfile(@RequestBody Map<String, Object> body) {
        Long uid = SecurityUtils.currentUserId();
        User u = userRepository.findById(uid).orElseThrow(() -> new ResourceNotFoundException("User", uid));
        if (body.containsKey("fullName") && body.get("fullName") instanceof String fn && !fn.isBlank()) u.setFullName(fn.trim());
        if (body.containsKey("phone")) u.setPhone((String) body.get("phone"));
        if (body.containsKey("bio")) u.setBio((String) body.get("bio"));
        userRepository.save(u);

        studentRepository.findByUserId(uid).ifPresent(s -> {
            if (body.containsKey("guardianName")) s.setGuardianName((String) body.get("guardianName"));
            if (body.containsKey("guardianPhone")) s.setGuardianPhone((String) body.get("guardianPhone"));
            if (body.containsKey("address")) s.setAddress((String) body.get("address"));
            if (body.containsKey("skills")) s.setSkills((String) body.get("skills"));
            studentRepository.save(s);
        });
        facultyRepository.findByUserId(uid).ifPresent(f -> {
            if (body.containsKey("specialization")) f.setSpecialization((String) body.get("specialization"));
            if (body.containsKey("qualification")) f.setQualification((String) body.get("qualification"));
            if (body.containsKey("officeRoom")) f.setOfficeRoom((String) body.get("officeRoom"));
            if (body.containsKey("officeHours")) f.setOfficeHours((String) body.get("officeHours"));
            facultyRepository.save(f);
        });
        return ApiResponse.ok("Profile updated", authService.buildProfile(uid));
    }

    @GetMapping("/directory")
    public ApiResponse<List<Map<String, Object>>> directory(@RequestParam(required = false) String q) {
        Long me = SecurityUtils.currentUserId();
        String query = q == null ? "" : q.toLowerCase().trim();
        return ApiResponse.ok(userRepository.findAll().stream()
                .filter(u -> u.isActive() && !u.getId().equals(me))
                .filter(u -> query.isEmpty() || u.getFullName().toLowerCase().contains(query) || u.getEmail().toLowerCase().contains(query))
                .map(DtoMapper::user)
                .toList());
    }
}
