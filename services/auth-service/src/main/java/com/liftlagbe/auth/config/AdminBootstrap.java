package com.liftlagbe.auth.config;

import com.liftlagbe.auth.domain.ApprovalStatus;
import com.liftlagbe.auth.domain.Gender;
import com.liftlagbe.auth.domain.User;
import com.liftlagbe.auth.domain.UserRole;
import com.liftlagbe.auth.repository.UserRepository;
import com.liftlagbe.auth.security.NidEncryption;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.EnumSet;
import java.util.Locale;

@Component
public class AdminBootstrap implements ApplicationRunner {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final NidEncryption nidEncryption;
    private final String adminUsername;
    private final String adminPassword;

    public AdminBootstrap(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            NidEncryption nidEncryption,
            @Value("${admin.username}") String adminUsername,
            @Value("${admin.password}") String adminPassword
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.nidEncryption = nidEncryption;
        this.adminUsername = adminUsername;
        this.adminPassword = adminPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (adminPassword == null || adminPassword.isBlank()) {
            throw new IllegalStateException("ADMIN_PASSWORD must be configured");
        }
        String email = adminUsername.trim().toLowerCase(Locale.ROOT);
        if (!email.contains("@")) {
            email = email + "@liftlagbe.local";
        }
        if (userRepository.findByEmailIgnoreCase(email).isPresent()) {
            return;
        }

        User admin = new User();
        admin.setFullName("LiftLagbe Administrator");
        admin.setEmail(email);
        admin.setNidEncrypted(nidEncryption.encrypt("ADMIN-" + email));
        admin.setGender(Gender.OTHER);
        admin.setPasswordHash(passwordEncoder.encode(adminPassword));
        admin.setApprovalStatus(ApprovalStatus.APPROVED);
        admin.setRoles(EnumSet.of(UserRole.ADMIN));
        userRepository.save(admin);
    }
}
