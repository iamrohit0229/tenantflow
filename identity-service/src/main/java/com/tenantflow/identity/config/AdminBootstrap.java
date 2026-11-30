package com.tenantflow.identity.config;

import com.tenantflow.identity.entity.Role;
import com.tenantflow.identity.entity.User;
import com.tenantflow.identity.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * Self-registration only ever yields USER, so the first ADMIN has to come from deployment config.
 * Skipped entirely when the email/password are not supplied.
 */
@Component
public class AdminBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);

    private final AdminBootstrapProperties properties;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminBootstrap(AdminBootstrapProperties properties,
                          UserRepository userRepository,
                          PasswordEncoder passwordEncoder) {
        this.properties = properties;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!StringUtils.hasText(properties.getEmail()) || !StringUtils.hasText(properties.getPassword())) {
            return;
        }

        User admin = userRepository.findByEmail(properties.getEmail()).orElseGet(() -> {
            User user = new User();
            user.setEmail(properties.getEmail());
            user.setPassword(passwordEncoder.encode(properties.getPassword()));
            return user;
        });

        if (admin.getId() != null && admin.getRole() == Role.ADMIN) {
            return;
        }
        admin.setRole(Role.ADMIN);
        userRepository.save(admin);
        log.info("Bootstrap admin ensured for {}", properties.getEmail());
    }
}
