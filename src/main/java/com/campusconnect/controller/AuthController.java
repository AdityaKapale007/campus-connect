package com.campusconnect.controller;

import com.campusconnect.dto.common.ApiResponse;
import com.campusconnect.entity.enums.Enums.Role;
import com.campusconnect.security.SecurityUtils;
import com.campusconnect.service.AuthService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<Map<String, Object>>> register(@Valid @RequestBody RegisterRequest req, HttpServletResponse res) {
        Map<String, Object> data = authService.registerStudent(
                req.fullName(), req.email(), req.password(), req.phone(),
                req.rollNumber(), req.departmentId(), req.courseId(), req.classId(), req.semester()
        );
        attachTokenCookie(res, (String) data.get("accessToken"));
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Student account created successfully", data));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<Map<String, Object>>> login(@Valid @RequestBody LoginRequest req, HttpServletResponse res) {
        Map<String, Object> data = authService.login(req.email(), req.password(), null);
        attachTokenCookie(res, (String) data.get("accessToken"));
        return ResponseEntity.ok(ApiResponse.ok("Login successful", data));
    }

    @PostMapping("/faculty-login")
    public ResponseEntity<ApiResponse<Map<String, Object>>> facultyLogin(@Valid @RequestBody LoginRequest req, HttpServletResponse res) {
        Map<String, Object> data = authService.login(req.email(), req.password(), Role.FACULTY);
        attachTokenCookie(res, (String) data.get("accessToken"));
        return ResponseEntity.ok(ApiResponse.ok("Faculty login successful", data));
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(HttpServletResponse res) {
        Cookie c = new Cookie("cc_token", "");
        c.setPath("/");
        c.setHttpOnly(true);
        c.setMaxAge(0);
        res.addCookie(c);
        return ResponseEntity.ok(ApiResponse.message("Logged out successfully"));
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<ApiResponse<Map<String, Object>>> forgotPassword(@Valid @RequestBody ForgotPasswordRequest req) {
        return ResponseEntity.ok(ApiResponse.ok(authService.createPasswordResetToken(req.email())));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<ApiResponse<Void>> resetPassword(@Valid @RequestBody ResetPasswordRequest req) {
        authService.resetPassword(req.token(), req.newPassword());
        return ResponseEntity.ok(ApiResponse.message("Password reset successfully. You can now sign in."));
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<Map<String, Object>>> me() {
        return ResponseEntity.ok(ApiResponse.ok(authService.buildProfile(SecurityUtils.currentUserId())));
    }

    @PostMapping("/change-password")
    public ResponseEntity<ApiResponse<Void>> changePassword(@Valid @RequestBody ChangePasswordRequest req) {
        authService.changePassword(SecurityUtils.currentUserId(), req.currentPassword(), req.newPassword());
        return ResponseEntity.ok(ApiResponse.message("Password changed successfully"));
    }

    private void attachTokenCookie(HttpServletResponse res, String token) {
        Cookie c = new Cookie("cc_token", token);
        c.setPath("/");
        c.setHttpOnly(true);
        c.setAttribute("SameSite", "Lax");
        c.setMaxAge(86400);
        res.addCookie(c);
    }

    public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {}
    public record RegisterRequest(
            @NotBlank @Size(min = 2, max = 120) String fullName,
            @NotBlank @Email String email,
            @NotBlank @Size(min = 8, max = 100) String password,
            String phone,
            @NotBlank @Size(min = 3, max = 40) String rollNumber,
            Long departmentId,
            Long courseId,
            Long classId,
            Integer semester
    ) {}
    public record ForgotPasswordRequest(@NotBlank @Email String email) {}
    public record ResetPasswordRequest(@NotBlank String token, @NotBlank @Size(min = 8, max = 100) String newPassword) {}
    public record ChangePasswordRequest(@NotBlank String currentPassword, @NotBlank @Size(min = 8, max = 100) String newPassword) {}
}
