package com.campusconnect.config;

import com.campusconnect.entity.Administrator;
import com.campusconnect.entity.PlatformSetting;
import com.campusconnect.entity.User;
import com.campusconnect.entity.enums.Enums.Role;
import com.campusconnect.repository.AdministratorRepository;
import com.campusconnect.repository.PlatformSettingRepository;
import com.campusconnect.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Production-safe initial bootstrap runner.
 * - Ensures default platform settings exist.
 * - Creates the initial ADMIN account ONLY when ADMIN_EMAIL and ADMIN_PASSWORD
 *   environment variables are explicitly provided and no admin exists with that email.
 * Never seeds demo students, faculty, fake data, or hardcoded passwords.
 */
@Component
public class BootstrapAdminRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(BootstrapAdminRunner.class);

    @Value("${ADMIN_EMAIL:}")
    private String adminEmail;

    @Value("${ADMIN_PASSWORD:}")
    private String adminPassword;

    @Value("${ADMIN_NAME:System Administrator}")
    private String adminName;

    private final UserRepository userRepository;
    private final AdministratorRepository administratorRepository;
    private final PlatformSettingRepository settingRepository;
    private final PasswordEncoder passwordEncoder;

    public BootstrapAdminRunner(UserRepository userRepository,
                                AdministratorRepository administratorRepository,
                                PlatformSettingRepository settingRepository,
                                PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.administratorRepository = administratorRepository;
        this.settingRepository = settingRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        ensureSetting("attendance.min_percentage", "75", "Minimum required attendance percentage across subjects");
        ensureSetting("college.name", "CampusConnect", "Institution display name");
        ensureSetting("academic.current_year", "2026-27", "Current active academic year");

        if (adminEmail != null && !adminEmail.isBlank() && adminPassword != null && !adminPassword.isBlank()) {
            String email = adminEmail.trim().toLowerCase();
            if (userRepository.existsByEmailIgnoreCase(email)) {
                return;
            }
            if (adminPassword.length() < 8) {
                log.warn("ADMIN_PASSWORD must be at least 8 characters; skipping initial admin bootstrap.");
                return;
            }
            User user = new User();
            user.setEmail(email);
            user.setFullName(adminName.trim());
            user.setPasswordHash(passwordEncoder.encode(adminPassword));
            user.setRole(Role.ADMIN);
            user.setActive(true);
            user = userRepository.save(user);

            Administrator admin = new Administrator();
            admin.setUser(user);
            admin.setAdminCode("ADM-001");
            admin.setDesignation("System Administrator");
            administratorRepository.save(admin);

            log.info("Initial administrator account created for {}", email);
        } else if (userRepository.countByRole(Role.ADMIN) == 0) {
            log.info("No administrator account found. Set ADMIN_EMAIL and ADMIN_PASSWORD environment variables to bootstrap the initial admin.");
        }
    }

    private void ensureSetting(String key, String value, String description) {
        if (settingRepository.findBySettingKey(key).isEmpty()) {
            settingRepository.save(new PlatformSetting(key, value, description));
        }
    }
}
