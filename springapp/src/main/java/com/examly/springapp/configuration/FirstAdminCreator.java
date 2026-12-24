package com.examly.springapp.configuration;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.examly.springapp.entity.Role;
import com.examly.springapp.entity.User;
import com.examly.springapp.repository.UserRepo;

/** Nobody can sign up as an admin, so the first one comes from the server's own settings. */
@Component
public class FirstAdminCreator implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(FirstAdminCreator.class);

    private final UserRepo userRepo;
    private final PasswordEncoder passwordEncoder;
    private final String username;
    private final String password;

    public FirstAdminCreator(UserRepo userRepo, PasswordEncoder passwordEncoder,
            @Value("${app.admin.username}") String username,
            @Value("${app.admin.password}") String password) {
        this.userRepo = userRepo;
        this.passwordEncoder = passwordEncoder;
        this.username = username;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (userRepo.existsByRole(Role.ADMIN)) {
            return;
        }
        if (username.isBlank() || password.isBlank()) {
            log.warn("There is no admin account. Set ADMIN_USERNAME and ADMIN_PASSWORD and restart to create one.");
            return;
        }
        if (password.length() < 8) {
            throw new IllegalStateException("ADMIN_PASSWORD must be at least 8 characters long.");
        }
        if (userRepo.existsByUsernameIgnoreCase(username)) {
            throw new IllegalStateException("ADMIN_USERNAME '" + username + "' is already taken by a non-admin account.");
        }
        userRepo.save(new User(username, passwordEncoder.encode(password), Role.ADMIN));
        log.info("Created the first admin account '{}'.", username);
    }
}
