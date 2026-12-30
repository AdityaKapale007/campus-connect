package com.campusconnect.security;

import com.campusconnect.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtils {
    private SecurityUtils() {}

    public static CustomUserDetails currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof CustomUserDetails cud)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        return cud;
    }

    public static Long currentUserId() {
        return currentUser().getId();
    }

    public static boolean isAdmin() {
        return currentUser().getRole().name().equals("ADMIN");
    }

    public static boolean isFaculty() {
        return currentUser().getRole().name().equals("FACULTY");
    }

    public static boolean isStudent() {
        return currentUser().getRole().name().equals("STUDENT");
    }
}
