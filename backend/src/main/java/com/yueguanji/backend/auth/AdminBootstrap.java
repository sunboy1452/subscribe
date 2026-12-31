package com.yueguanji.backend.auth;

import com.yueguanji.backend.users.EmployeeUser;
import com.yueguanji.backend.users.EmployeeUserRepository;
import com.yueguanji.backend.users.UserStatus;
import com.yueguanji.backend.users.UserType;
import java.time.LocalDate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Order(1)
public class AdminBootstrap implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);
    private static final String SYSTEM_ADMIN_NAME = "系统管理员";

    private final AdminAccountRepository legacyAccounts;
    private final EmployeeUserRepository users;
    private final AuthService authService;
    private final String username;
    private final String password;

    public AdminBootstrap(
            AdminAccountRepository legacyAccounts,
            EmployeeUserRepository users,
            AuthService authService,
            @Value("${app.bootstrap-admin.username}") String username,
            @Value("${app.bootstrap-admin.password}") String password) {
        this.legacyAccounts = legacyAccounts;
        this.users = users;
        this.authService = authService;
        this.username = username;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(String... args) {
        migrateLegacyAccounts();

        String normalizedUsername = username == null ? "" : username.trim();
        var existingAdmin = users.findByUsernameIgnoreCase(normalizedUsername);
        if (existingAdmin.isPresent()) {
            EmployeeUser user = existingAdmin.get();
            user.update(SYSTEM_ADMIN_NAME, user.getPhone(), UserType.SYSTEM_USER);
            user.markProtectedAccount();
            return;
        }
        if (users.existsByProtectedAccountTrue()) return;
        if (password == null || password.isBlank()) {
            throw new IllegalStateException("Set ADMIN_USERNAME and ADMIN_PASSWORD in .env before the first startup.");
        }
        if (password.length() < 6) {
            throw new IllegalStateException("ADMIN_PASSWORD must contain at least 6 characters.");
        }
        if (normalizedUsername.length() < 3 || normalizedUsername.length() > 100) {
            throw new IllegalStateException("ADMIN_USERNAME must contain between 3 and 100 characters.");
        }
        EmployeeUser admin = new EmployeeUser(
                java.util.UUID.randomUUID().toString(),
                SYSTEM_ADMIN_NAME,
                "",
                "",
                UserStatus.ENABLED,
                UserType.SYSTEM_USER,
                LocalDate.now(),
                normalizedUsername,
                authService.encodePassword(password));
        admin.markProtectedAccount();
        users.save(admin);
        log.info("Created the initial system user '{}'.", normalizedUsername);
    }

    private void migrateLegacyAccounts() {
        for (AdminAccount legacy : legacyAccounts.findAll()) {
            var existingById = users.findById(legacy.getId());
            if (existingById.isPresent()) {
                EmployeeUser user = existingById.get();
                user.markProtectedAccount();
                if (legacy.getUsername().equalsIgnoreCase(username == null ? "" : username.trim())
                        || legacy.getUsername().equalsIgnoreCase("admin")) {
                    user.update(SYSTEM_ADMIN_NAME, user.getPhone(), UserType.SYSTEM_USER);
                }
                continue;
            }
            var existing = users.findByUsernameIgnoreCase(legacy.getUsername());
            if (existing.isPresent()) {
                existing.get().markProtectedAccount();
                if (legacy.getUsername().equalsIgnoreCase(username == null ? "" : username.trim())
                        || legacy.getUsername().equalsIgnoreCase("admin")) {
                    existing.get().update(SYSTEM_ADMIN_NAME, existing.get().getPhone(), UserType.SYSTEM_USER);
                }
                continue;
            }
            EmployeeUser migrated = new EmployeeUser(
                    legacy.getId(),
                    legacy.getUsername().equalsIgnoreCase(username == null ? "" : username.trim())
                                    || legacy.getUsername().equalsIgnoreCase("admin")
                            ? SYSTEM_ADMIN_NAME
                            : legacy.getDisplayName(),
                    "",
                    "",
                    legacy.isActive() ? UserStatus.ENABLED : UserStatus.DISABLED,
                    UserType.SYSTEM_USER,
                    legacy.getCreatedAt().atZone(java.time.ZoneId.systemDefault()).toLocalDate(),
                    legacy.getUsername(),
                    legacy.getPasswordHash());
            migrated.markProtectedAccount();
            users.save(migrated);
            log.info("Migrated legacy administrator '{}' into employee_users.", legacy.getUsername());
        }
    }
}
