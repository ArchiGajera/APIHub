package com.apihub.notification;

import com.apihub.common.ApiException;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

/** Rows are created by database triggers (V7). Billing is simulated. */
@RestController @RequestMapping("/api/v1")
public class NotificationController {
    private final JdbcClient jdbc;
    NotificationController(JdbcClient jdbc) { this.jdbc = jdbc; }

    @GetMapping("/notifications")
    List<Map<String, Object>> list(@AuthenticationPrincipal Jwt jwt) {
        return jdbc.sql("""
            SELECT id, message, created_at AS at, read_at IS NOT NULL AS read
            FROM notifications WHERE user_id = ? ORDER BY id DESC LIMIT 50""")
            .param(UUID.fromString(jwt.getSubject())).query().listOfRows();
    }

    @PatchMapping("/notifications/{id}/read")
    void read(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        int rows = jdbc.sql("""
            UPDATE notifications SET read_at = coalesce(read_at, now()) WHERE id = ? AND user_id = ?""")
            .params(id, UUID.fromString(jwt.getSubject())).update();
        if (rows == 0) throw new ApiException(HttpStatus.NOT_FOUND, "Not found.");
    }

    @GetMapping("/invoices")
    List<Map<String, Object>> invoices(@AuthenticationPrincipal Jwt jwt) {
        return jdbc.sql("""
            SELECT i.id, a.name AS api, i.amount_cents AS "amountCents", i.created_at AS at
            FROM invoices i JOIN subscriptions s ON s.id = i.subscription_id JOIN apis a ON a.id = s.api_id
            JOIN organization_members m ON m.organization_id = s.organization_id
            WHERE m.user_id = ? ORDER BY i.id DESC LIMIT 100""")
            .param(UUID.fromString(jwt.getSubject())).query().listOfRows();
    }
}
