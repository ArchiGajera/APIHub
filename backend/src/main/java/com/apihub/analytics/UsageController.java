package com.apihub.analytics;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

/** The scope comes from the signed token's role, never from the request. */
@RestController @RequestMapping("/api/v1/analytics")
public class UsageController {
    private final JdbcClient jdbc;
    private final String usage;
    private final String performance;

    UsageController(JdbcClient jdbc) throws IOException {
        this.jdbc = jdbc;
        this.usage = load("sql/usage.sql");
        this.performance = load("sql/performance.sql");
    }

    private static String load(String path) throws IOException {
        return new ClassPathResource(path).getContentAsString(StandardCharsets.UTF_8);
    }

    private static String scope(Jwt jwt) { return jwt.getClaimAsStringList("roles").getFirst().toLowerCase(Locale.ROOT); }

    @GetMapping("/usage")
    List<Map<String, Object>> usage(@AuthenticationPrincipal Jwt jwt, @RequestParam(defaultValue = "0") int page) {
        return jdbc.sql(usage).param("scope", scope(jwt)).param("user", jwt.getSubject())
            .param("page", Math.clamp(page, 0, 100_000)).query().listOfRows();
    }

    @GetMapping("/performance")
    List<Map<String, Object>> performance(@AuthenticationPrincipal Jwt jwt, @RequestParam(defaultValue = "30") int days) {
        return jdbc.sql(performance).param("scope", scope(jwt)).param("user", jwt.getSubject())
            .param("days", Math.clamp(days, 1, 365)).query().listOfRows();
    }
}
