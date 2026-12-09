package com.aetherledger.security;

import com.aetherledger.entity.User;
import com.aetherledger.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class AdminInitializer implements CommandLineRunner {

    private final UserRepository repository;
    private final PasswordEncoder encoder;

    public AdminInitializer(
            UserRepository repository,
            PasswordEncoder encoder) {
        this.repository = repository;
        this.encoder = encoder;
    }

    @Override
    public void run(String... args) {

        String email = "admin@aetherledger.local";
        String password = System.getenv("AETHER_ADMIN_PASSWORD");

        if (repository.existsByEmail(email)) {
            return;
        }

        if (password == null || password.length() < 8 ||
            password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) {

            throw new IllegalStateException(
                "Set AETHER_ADMIN_PASSWORD before starting AetherLedger"
            );
        }

        User admin = new User();

        admin.name = "Administrator";
        admin.email = email;
        admin.password = encoder.encode(password);
        admin.role = "ADMIN";

        repository.save(admin);

        System.out.println("Administrator account created.");
    }
}