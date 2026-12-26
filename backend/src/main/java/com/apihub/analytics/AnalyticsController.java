package com.apihub.analytics;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

/** The scope comes from the route, which SecurityConfig restricts by role; never from a parameter. */
@RestController @RequestMapping(value = "/api/v1/analytics", produces = MediaType.APPLICATION_JSON_VALUE)
public class AnalyticsController {
    private final JdbcClient jdbc;
    private final String sql;

    AnalyticsController(JdbcClient jdbc) throws IOException {
        this.jdbc = jdbc;
        this.sql = new ClassPathResource("sql/analytics.sql").getContentAsString(StandardCharsets.UTF_8);
    }

    @GetMapping("/consumer")
    String consumer(@AuthenticationPrincipal Jwt jwt, @RequestParam(defaultValue = "30") int days) { return query("consumer", jwt, days); }

    @GetMapping("/provider")
    String provider(@AuthenticationPrincipal Jwt jwt, @RequestParam(defaultValue = "30") int days) { return query("provider", jwt, days); }

    @GetMapping("/admin")
    String admin(@AuthenticationPrincipal Jwt jwt, @RequestParam(defaultValue = "30") int days) { return query("admin", jwt, days); }

    private String query(String scope, Jwt jwt, int days) {
        return jdbc.sql(sql).param("scope", scope).param("user", jwt.getSubject())
            .param("days", Math.clamp(days, 1, 365)).query(String.class).single();
    }
}
