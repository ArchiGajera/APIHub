package com.apihub.subscription;

import com.apihub.auth.SecureTokens;
import com.apihub.common.ApiException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.*;
import java.util.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

/** Plans, subscriptions and keys. Every query is scoped to the caller's organizations. Billing is simulated. */
@RestController @RequestMapping("/api/v1")
public class AccessController {
    record NewPlan(@NotBlank @Size(max = 40) String name, @Min(0) int priceCents, @Min(1) int monthlyQuota, @Min(1) int ratePerMinute) {}
    record Subscribe(@NotNull UUID organizationId, @NotNull UUID planId) {}
    record NewKey(@NotNull UUID subscriptionId, Instant expiresAt) {}

    private final JdbcClient jdbc;
    AccessController(JdbcClient jdbc) { this.jdbc = jdbc; }

    private static UUID user(Jwt jwt) { return UUID.fromString(jwt.getSubject()); }
    private static void changed(int rows) { if (rows == 0) throw new ApiException(HttpStatus.NOT_FOUND, "Not found."); }

    @GetMapping("/marketplace/apis/{id}/plans")
    List<Map<String, Object>> plans(@PathVariable UUID id) {
        return jdbc.sql("""
            SELECT p.id, p.name, p.price_cents AS "priceCents", p.monthly_quota AS "monthlyQuota", p.rate_per_minute AS "ratePerMinute"
            FROM subscription_plans p JOIN apis a ON a.id = p.api_id
            WHERE a.id = ? AND a.status = 'PUBLISHED' AND a.deleted_at IS NULL ORDER BY p.price_cents""").param(id).query().listOfRows();
    }

    @PostMapping("/apis/{id}/plans") @ResponseStatus(HttpStatus.CREATED)
    void addPlan(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody NewPlan p) {
        try {
            changed(jdbc.sql("""
                INSERT INTO subscription_plans (api_id, name, price_cents, monthly_quota, rate_per_minute)
                SELECT a.id, ?, ?, ?, ? FROM apis a JOIN organization_members m ON m.organization_id = a.organization_id
                WHERE a.id = ? AND m.user_id = ? AND a.deleted_at IS NULL""")
                .params(p.name().trim(), p.priceCents(), p.monthlyQuota(), p.ratePerMinute(), id, user(jwt)).update());
        } catch (DataIntegrityViolationException e) { throw new ApiException(HttpStatus.CONFLICT, "A plan with that name exists."); }
    }

    @PostMapping("/apis/{id}/subscribe") @ResponseStatus(HttpStatus.CREATED)
    void subscribe(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody Subscribe s) {
        try {
            changed(jdbc.sql("""
                INSERT INTO subscriptions (organization_id, api_id, plan_id)
                SELECT m.organization_id, p.api_id, p.id FROM subscription_plans p JOIN apis a ON a.id = p.api_id
                JOIN organization_members m ON m.organization_id = ? AND m.user_id = ?
                WHERE p.id = ? AND a.id = ? AND a.status = 'PUBLISHED' AND a.deleted_at IS NULL""")
                .params(s.organizationId(), user(jwt), s.planId(), id).update());
        } catch (DataIntegrityViolationException e) { throw new ApiException(HttpStatus.CONFLICT, "Already subscribed to this API."); }
    }

    @GetMapping("/subscriptions")
    List<Map<String, Object>> subscriptions(@AuthenticationPrincipal Jwt jwt) {
        return jdbc.sql("""
            SELECT s.id, s.status, a.name AS api, p.name AS plan, o.name AS organization FROM subscriptions s
            JOIN apis a ON a.id = s.api_id JOIN subscription_plans p ON p.id = s.plan_id
            JOIN organizations o ON o.id = s.organization_id
            JOIN organization_members m ON m.organization_id = s.organization_id
            WHERE m.user_id = ? ORDER BY s.starts_at DESC""").param(user(jwt)).query().listOfRows();
    }

    @PostMapping("/subscriptions/{id}/cancel")
    void cancel(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        changed(jdbc.sql("""
            UPDATE subscriptions s SET status = 'CANCELLED', ends_at = now() FROM organization_members m
            WHERE s.id = ? AND s.status = 'ACTIVE' AND m.organization_id = s.organization_id
              AND m.user_id = ? AND m.member_role = 'OWNER'""").params(id, user(jwt)).update());
    }

    @PostMapping("/api-keys") @ResponseStatus(HttpStatus.CREATED)
    Map<String, String> createKey(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody NewKey body) {
        if (body.expiresAt() != null) {
            var now = Instant.now();
            if (!body.expiresAt().isAfter(now))
                throw new ApiException(HttpStatus.BAD_REQUEST, "Expiry date must be in the future.");
            if (body.expiresAt().isAfter(now.plus(Duration.ofDays(366))))
                throw new ApiException(HttpStatus.BAD_REQUEST, "Expiry date can be at most one year ahead.");
        }
        var key = "ah_live_" + SecureTokens.generate();
        changed(jdbc.sql("""
            INSERT INTO api_keys (subscription_id, user_id, key_hash, prefix, expires_at)
            SELECT s.id, m.user_id, ?, ?, ? FROM subscriptions s
            JOIN organization_members m ON m.organization_id = s.organization_id
            WHERE s.id = ? AND m.user_id = ? AND s.status = 'ACTIVE'""")
            .params(SecureTokens.hash(key), key.substring(0, 12),
                body.expiresAt() == null ? null : java.sql.Timestamp.from(body.expiresAt()),
                body.subscriptionId(), user(jwt)).update());
        return Map.of("key", key); // the only time it is returned
    }

    @GetMapping("/api-keys")
    List<Map<String, Object>> keys(@AuthenticationPrincipal Jwt jwt) {
        return jdbc.sql("""
            SELECT k.id, k.prefix, a.name AS api, k.revoked_at IS NOT NULL AS revoked,
                   k.expires_at AS "expiresAt", k.last_used_at AS "lastUsedAt"
            FROM api_keys k
            JOIN subscriptions s ON s.id = k.subscription_id JOIN apis a ON a.id = s.api_id
            JOIN organization_members m ON m.organization_id = s.organization_id
            WHERE m.user_id = ? ORDER BY k.created_at DESC""").param(user(jwt)).query().listOfRows();
    }

    @PostMapping("/api-keys/{id}/revoke")
    void revoke(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        changed(jdbc.sql("""
            UPDATE api_keys k SET revoked_at = now() FROM subscriptions s, organization_members m
            WHERE k.id = ? AND k.revoked_at IS NULL AND s.id = k.subscription_id AND m.organization_id = s.organization_id
              AND m.user_id = ? AND (k.user_id = m.user_id OR m.member_role = 'OWNER')""").params(id, user(jwt)).update());
    }
}
