package com.apihub.auth;

import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Creates the first admin from ADMIN_EMAIL and ADMIN_PASSWORD. Never changes an existing account. */
@Component
class AdminSeeder implements CommandLineRunner {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final String email;
    private final String password;

    AdminSeeder(UserRepository users, PasswordEncoder encoder,
                @Value("${ADMIN_EMAIL:}") String email, @Value("${ADMIN_PASSWORD:}") String password) {
        this.users = users; this.encoder = encoder; this.email = email; this.password = password;
    }

    @Override
    public void run(String... args) {
        if (email.isBlank() || password.length() < 12 || users.findByEmailIgnoreCase(email).isPresent()) return;
        var user = new User();
        user.name = "Platform admin";
        user.email = email.toLowerCase(Locale.ROOT);
        user.passwordHash = encoder.encode(password);
        user.roleIds.add((short) 1);
        users.save(user);
    }
}
