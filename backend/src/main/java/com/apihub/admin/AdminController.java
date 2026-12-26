package com.apihub.admin;

import com.apihub.common.ApiException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.springframework.core.io.ClassPathResource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

/** ADMIN only (SecurityConfig). Every change writes its audit row in the same statement. */
@RestController @RequestMapping("/api/v1/admin")
public class AdminController {
    record Status(@NotNull @Pattern(regexp = "ACTIVE|SUSPENDED") String status) {}
    record Suspension(@NotNull Boolean suspended) {}
    record Category(@NotBlank @Size(max = 60) String name) {}

    private final JdbcClient jdbc;
    private final String userStatusSql;

    AdminController(JdbcClient jdbc) throws IOException {
        this.jdbc = jdbc;
        this.userStatusSql = new ClassPathResource("sql/set_user_status.sql").getContentAsString(StandardCharsets.UTF_8);
    }

    @GetMapping("/users")
    List<Map<String, Object>> users() {
        return jdbc.sql("""
            SELECT id, name, email, status FROM users ORDER BY created_at DESC LIMIT 200""").query().listOfRows();
    }

    @PatchMapping("/users/{id}/status")
    void userStatus(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody Status body) {
        changed(jdbc.sql(userStatusSql).param("status", body.status()).param("id", id.toString())
            .param("actor", jwt.getSubject()).update());
    }

    @GetMapping("/organizations")
    List<Map<String, Object>> organizations() {
        return jdbc.sql("""
            SELECT o.id, o.name, count(m.user_id) AS members FROM organizations o
            LEFT JOIN organization_members m ON m.organization_id = o.id GROUP BY o.id ORDER BY o.name LIMIT 200""").query().listOfRows();
    }

    @GetMapping("/subscriptions")
    List<Map<String, Object>> subscriptions() {
        return jdbc.sql("""
            SELECT s.id, o.name AS organization, a.name AS api, p.name AS plan, s.status
            FROM subscriptions s JOIN organizations o ON o.id = s.organization_id JOIN apis a ON a.id = s.api_id
            JOIN subscription_plans p ON p.id = s.plan_id ORDER BY s.starts_at DESC LIMIT 200""").query().listOfRows();
    }

    @GetMapping("/apis/all")
    List<Map<String, Object>> apis() {
        return jdbc.sql("""
            SELECT id, name, slug, status FROM apis WHERE deleted_at IS NULL ORDER BY name LIMIT 200""").query().listOfRows();
    }

    /** Lifting a suspension returns the API to draft, so it is reviewed again. */
    @PatchMapping("/apis/{id}/suspension")
    void suspension(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody Suspension body) {
        var next = body.suspended() ? "SUSPENDED" : "DRAFT";
        changed(jdbc.sql("""
            WITH changed AS (
              UPDATE apis SET status = ?, updated_at = now()
              WHERE id = ? AND deleted_at IS NULL AND (status = 'SUSPENDED') <> ? RETURNING id)
            INSERT INTO audit_logs (actor_id, action, target) SELECT ?, ?, id::text FROM changed""")
            .params(next, id, body.suspended(), UUID.fromString(jwt.getSubject()), "API_" + next).update());
    }

    @PostMapping("/categories") @ResponseStatus(HttpStatus.CREATED)
    void category(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody Category body) {
        try {
            jdbc.sql("""
                WITH added AS (INSERT INTO api_categories (name) VALUES (?) RETURNING name)
                INSERT INTO audit_logs (actor_id, action, target) SELECT ?, 'CATEGORY_ADDED', name FROM added""")
                .params(body.name().trim(), UUID.fromString(jwt.getSubject())).update();
        } catch (DataIntegrityViolationException e) { throw new ApiException(HttpStatus.CONFLICT, "That category exists."); }
    }

    @GetMapping("/audit-logs")
    List<Map<String, Object>> auditLogs() {
        return jdbc.sql("""
            SELECT l.id, u.email AS actor, l.action, l.target, l.created_at AS at FROM audit_logs l
            JOIN users u ON u.id = l.actor_id ORDER BY l.id DESC LIMIT 200""").query().listOfRows();
    }

    private static void changed(int rows) {
        if (rows == 0) throw new ApiException(HttpStatus.CONFLICT, "Nothing was changed.");
    }
}
