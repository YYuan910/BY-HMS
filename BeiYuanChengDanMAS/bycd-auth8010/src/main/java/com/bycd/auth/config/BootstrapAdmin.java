package com.bycd.auth.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

@Component
@Profile("bootstrap")
@RequiredArgsConstructor
@Slf4j
public class BootstrapAdmin implements CommandLineRunner {
    private final JdbcTemplate jdbc;
    private final TransactionTemplate transaction;
    private final PasswordEncoder passwordEncoder;
    private final Environment environment;

    @Override
    public void run(String... args) {
        String phone = environment.getRequiredProperty("BYCD_BOOTSTRAP_PHONE");
        String password = environment.getRequiredProperty("BYCD_BOOTSTRAP_PASSWORD");
        if (!phone.matches("^1[3-9]\\d{9}$") || password.length() < 12 || password.length() > 20) {
            throw new IllegalArgumentException("Bootstrap requires a valid phone and a 12-20 character password");
        }
        transaction.executeWithoutResult(status -> {
            // Lock the reference role before checking for an existing administrator.
            Long role = jdbc.queryForObject(
                    "SELECT id FROM role WHERE role_code = 'SUPER_ADMIN' AND status = 1 FOR UPDATE", Long.class);
            Long existing = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM admin_user WHERE admin_type = 2", Long.class);
            if (existing == null || existing > 0) {
                throw new IllegalStateException("A platform administrator already exists");
            }
            jdbc.update("INSERT INTO account (phone, password_hash, user_type, nickname, status) VALUES (?, ?, 4, ?, 1)",
                    phone, passwordEncoder.encode(password), "平台管理员");
            Long accountId = jdbc.queryForObject("SELECT id FROM account WHERE phone = ?", Long.class, phone);
            jdbc.update("INSERT INTO admin_user (account_id, admin_type, hospital_id, real_name, phone, status) VALUES (?, 2, 0, ?, ?, 1)",
                    accountId, "平台管理员", phone);
            Long adminId = jdbc.queryForObject("SELECT id FROM admin_user WHERE account_id = ?", Long.class, accountId);
            jdbc.update("INSERT INTO admin_user_role (admin_user_id, role_id) VALUES (?, ?)", adminId, role);
        });
        log.info("Administrator initialized. Restart without bootstrap and remove bootstrap credentials.");
    }
}
