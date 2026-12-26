package com.apihub.gateway;

import com.apihub.auth.SecureTokens;
import com.apihub.common.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.*;
import java.util.*;
import org.springframework.core.io.ClassPathResource;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.http.*;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.*;

@RestController
public class GatewayController {
    private record Access(UUID keyId, UUID subscriptionId, UUID apiId, String slug, String apiStatus, boolean subscribed,
                          Instant subscribedAt, int quota, int rate) {}
    private record Route(String path, String baseUrl) {}
    private static final int MAX_REQUEST = 1_000_000;

    private final JdbcClient jdbc;
    private final StringRedisTemplate redis;
    private final UpstreamUrlValidator validator;
    private final Forwarder forwarder = new Forwarder(10_000);
    private final DefaultRedisScript<Long> bucket = new DefaultRedisScript<>();
    private final String quotaSql;

    GatewayController(JdbcClient jdbc, StringRedisTemplate redis, UpstreamUrlValidator validator) throws IOException {
        this.jdbc = jdbc; this.redis = redis; this.validator = validator;
        bucket.setLocation(new ClassPathResource("redis/token_bucket.lua"));
        bucket.setResultType(Long.class);
        quotaSql = new ClassPathResource("sql/consume_quota.sql").getContentAsString(StandardCharsets.UTF_8);
    }

    @RequestMapping(value = "/gateway/{slug}/{version}/**",
        method = {RequestMethod.GET, RequestMethod.POST, RequestMethod.PUT, RequestMethod.PATCH, RequestMethod.DELETE})
    ResponseEntity<byte[]> handle(@PathVariable String slug, @PathVariable String version,
                                  @RequestHeader(name = "X-API-Key", required = false) String key,
                                  HttpServletRequest request) throws IOException {
        long started = System.nanoTime();
        var access = authenticate(key);
        var correlation = UUID.randomUUID();
        var prefix = request.getContextPath() + "/gateway/" + slug + "/" + version;
        var path = request.getRequestURI().substring(prefix.length());
        int status = 500;
        try {
            var response = proceed(access, slug, version, path, correlation, request);
            status = response.getStatusCode().value();
            return response;
        } catch (ApiException e) {
            status = e.status().value();
            throw e;
        } finally {
            jdbc.sql("""
                INSERT INTO api_usage_logs (subscription_id, api_id, api_key_id, method, path, status, latency_ms, correlation_id)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)""")
                .params(access.subscriptionId(), access.apiId(), access.keyId(), request.getMethod(),
                    path.substring(0, Math.min(path.length(), 300)), status, (int) ((System.nanoTime() - started) / 1_000_000), correlation)
                .update();
            jdbc.sql("UPDATE api_keys SET last_used_at = now() WHERE id = ?").param(access.keyId()).update();
        }
    }

    private Access authenticate(String key) {
        if (key == null || key.length() > 100) throw fail(HttpStatus.UNAUTHORIZED, "Invalid or missing API key.");
        return jdbc.sql("""
            SELECT k.id, s.id, a.id, a.slug, a.status, s.status = 'ACTIVE' AND (s.ends_at IS NULL OR s.ends_at > now()),
                   s.starts_at, p.monthly_quota, p.rate_per_minute
            FROM api_keys k JOIN subscriptions s ON s.id = k.subscription_id JOIN apis a ON a.id = s.api_id
            JOIN subscription_plans p ON p.id = s.plan_id JOIN users u ON u.id = k.user_id
            JOIN organization_members m ON m.organization_id = s.organization_id AND m.user_id = k.user_id
            WHERE k.key_hash = ? AND k.revoked_at IS NULL AND (k.expires_at IS NULL OR k.expires_at > now())
              AND u.status = 'ACTIVE' AND a.deleted_at IS NULL""")
            .param(SecureTokens.hash(key))
            .query((rs, n) -> new Access(rs.getObject(1, UUID.class), rs.getObject(2, UUID.class), rs.getObject(3, UUID.class),
                rs.getString(4), rs.getString(5), rs.getBoolean(6), rs.getTimestamp(7).toInstant(), rs.getInt(8), rs.getInt(9)))
            .optional().orElseThrow(() -> fail(HttpStatus.UNAUTHORIZED, "Invalid or missing API key."));
    }

    private ResponseEntity<byte[]> proceed(Access access, String slug, String version, String path, UUID correlation,
                                           HttpServletRequest request) throws IOException {
        if (!access.slug().equals(slug)) throw fail(HttpStatus.FORBIDDEN, "This key is for a different API.");
        if (!access.apiStatus().equals("PUBLISHED")) throw fail(HttpStatus.NOT_FOUND, "API not found.");
        if (!access.subscribed()) throw fail(HttpStatus.FORBIDDEN, "Subscription is not active.");
        var route = jdbc.sql("""
            SELECT e.path, v.base_url FROM api_versions v JOIN api_endpoints e ON e.version_id = v.id
            WHERE v.api_id = ? AND v.version = ? AND e.method = ? ORDER BY strpos(e.path, '{'), e.path""")
            .params(access.apiId(), version, request.getMethod())
            .query((rs, n) -> new Route(rs.getString(1), rs.getString(2))).list().stream()
            .filter(r -> EndpointPath.matches(r.path(), path)).findFirst()
            .orElseThrow(() -> fail(HttpStatus.NOT_FOUND, "Endpoint not found."));
        limit(access);
        var body = request.getInputStream().readNBytes(MAX_REQUEST + 1);
        if (body.length > MAX_REQUEST) throw fail(HttpStatus.CONTENT_TOO_LARGE, "Request body is too large.");

        var headers = new LinkedHashMap<String, String>(); // allowlist; X-API-Key is never forwarded
        for (var name : List.of("Accept", "Content-Type"))
            if (request.getHeader(name) != null) headers.put(name, request.getHeader(name));
        headers.put("X-Correlation-Id", correlation.toString());

        Forwarder.Response upstream;
        try {
            var address = validator.validate(route.baseUrl()).getFirst();
            var base = route.baseUrl().replaceAll("/+$", "");
            var query = request.getQueryString();
            var target = URI.create(base + path + (query == null ? "" : "?" + query));
            upstream = forwarder.send(address, target, request.getMethod(), headers, body);
        } catch (SocketTimeoutException e) {
            throw fail(HttpStatus.GATEWAY_TIMEOUT, "The upstream API timed out.");
        } catch (IOException | IllegalArgumentException e) {
            throw fail(HttpStatus.BAD_GATEWAY, "The upstream API could not be reached.");
        }
        // sandbox and nosniff stop upstream HTML running on the APIHub origin
        return ResponseEntity.status(upstream.status())
            .header(HttpHeaders.CONTENT_TYPE, upstream.headers().getOrDefault("content-type", "application/octet-stream"))
            .header("Content-Security-Policy", "sandbox").header("X-Content-Type-Options", "nosniff")
            .header("X-Correlation-Id", correlation.toString()).body(upstream.body());
    }

    /** Fails closed if Redis is unavailable. */
    private void limit(Access access) {
        Long allowed;
        try { allowed = redis.execute(bucket, List.of("rate:" + access.subscriptionId()), String.valueOf(access.rate())); }
        catch (DataAccessException e) { throw fail(HttpStatus.SERVICE_UNAVAILABLE, "Try again shortly."); }
        if (allowed == null || allowed != 1) throw fail(HttpStatus.TOO_MANY_REQUESTS, "Rate limit exceeded.");
        var period = Timestamp.from(QuotaPeriod.start(access.subscribedAt(), Instant.now()));
        jdbc.sql(quotaSql).param("sub", access.subscriptionId().toString()).param("period", period).param("quota", access.quota())
            .query(Integer.class).optional()
            .orElseThrow(() -> fail(HttpStatus.TOO_MANY_REQUESTS, "Monthly quota exhausted."));
    }

    private static ApiException fail(HttpStatus status, String message) { return new ApiException(status, message); }
}
