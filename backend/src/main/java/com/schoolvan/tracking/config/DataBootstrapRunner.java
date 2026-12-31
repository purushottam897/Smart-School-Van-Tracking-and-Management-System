package com.schoolvan.tracking.config;

import com.schoolvan.tracking.entity.Enums.Role;
import com.schoolvan.tracking.entity.Enums.UserStatus;
import com.schoolvan.tracking.entity.User;
import com.schoolvan.tracking.repository.UserRepository;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Bootstraps ONLY the initial ADMIN account from environment variables if no ADMIN exists yet.
 * Never seeds fake drivers, students, or parents.
 */
@Component
public class DataBootstrapRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataBootstrapRunner.class);

    private final AppProperties properties;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DataBootstrapRunner(AppProperties properties, UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.properties = properties;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (userRepository.existsByRole(Role.ADMIN)) {
            return;
        }
        AppProperties.BootstrapAdmin cfg = properties.bootstrapAdmin();
        if (cfg.email() == null || cfg.email().isBlank() || cfg.password() == null || cfg.password().isBlank()) {
            log.warn("No ADMIN account exists and BOOTSTRAP_ADMIN_EMAIL / BOOTSTRAP_ADMIN_PASSWORD are not set.");
            return;
        }
        User admin = new User();
        admin.setEmail(cfg.email().trim().toLowerCase());
        admin.setMobileNumber(cfg.mobile() == null || cfg.mobile().isBlank() ? "+910000000000" : cfg.mobile().trim());
        admin.setFullName(cfg.fullName() == null || cfg.fullName().isBlank() ? "System Administrator" : cfg.fullName().trim());
        admin.setPasswordHash(passwordEncoder.encode(cfg.password()));
        admin.setRole(Role.ADMIN);
        admin.setStatus(UserStatus.ACTIVE);
        admin.setPasswordChangedAt(Instant.now());
        userRepository.save(admin);
        log.info("Bootstrapped initial ADMIN account ({}) from environment configuration.", admin.getEmail());
    }
}
