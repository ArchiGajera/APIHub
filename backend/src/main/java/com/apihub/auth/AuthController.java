package com.apihub.auth;

import com.apihub.common.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.Duration;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/v1/auth")
public class AuthController {
    record Register(@NotBlank @Size(max = 100) String name, @NotBlank @Email @Size(max = 254) String email,
                    @NotNull @Size(min = 8, max = 72) String password, @NotNull @Pattern(regexp = "CONSUMER|PROVIDER") String role) {}
    record Login(@NotBlank String email, @NotBlank String password) {}
    record UpdateProfile(@NotBlank @Size(max = 100) String name) {}
    record ChangePassword(@NotBlank String currentPassword, @NotNull @Size(min = 8, max = 72) String newPassword) {}

    private final AuthService auth;
    private final LoginRateLimiter limiter;
    private final String origin;
    private final boolean secure;

    AuthController(AuthService auth, StringRedisTemplate redis,
                   @Value("${app.origin}") String origin, @Value("${app.cookie-secure}") boolean secure) {
        this.auth = auth;
        this.origin = origin;
        this.secure = secure;
        var script = new DefaultRedisScript<Long>();
        script.setLocation(new ClassPathResource("redis/login_rate_limit.lua"));
        script.setResultType(Long.class);
        this.limiter = new LoginRateLimiter(new LoginRateLimiter.Store() {
            @Override
            public boolean allow(String key, int limit, int windowSeconds) {
                Long allowed = redis.execute(script, List.of(key), String.valueOf(limit), String.valueOf(windowSeconds));
                return allowed != null && allowed == 1L;
            }

            @Override
            public void reset(String key) {
                redis.delete(key);
            }
        });
    }

    @PostMapping("/register") @ResponseStatus(HttpStatus.CREATED)
    void register(@Valid @RequestBody Register r) { auth.register(r.name(), r.email(), r.password(), r.role()); }

    @PostMapping("/login")
    ResponseEntity<?> login(@Valid @RequestBody Login r, HttpServletRequest request) {
        String ip = request.getRemoteAddr();
        boolean allowed;
        try { allowed = limiter.allow(r.email(), ip); }
        catch (DataAccessException e) { throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Try again shortly."); }
        if (!allowed) throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Too many login attempts. Try again later.");
        var result = auth.login(r.email(), r.password());
        try { limiter.resetAccount(r.email(), ip); }
        catch (DataAccessException ignored) {}
        return session(result);
    }

    @PostMapping("/refresh")
    ResponseEntity<?> refresh(@CookieValue(name = "refresh", required = false) String token,
                              @RequestHeader(name = "Origin", required = false) String from) {
        checkOrigin(from);
        return session(auth.refresh(token));
    }

    @PostMapping("/logout")
    ResponseEntity<Void> logout(@CookieValue(name = "refresh", required = false) String token,
                                @RequestHeader(name = "Origin", required = false) String from) {
        checkOrigin(from);
        auth.logout(token);
        return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO)).build();
    }

    @GetMapping("/me")
    AuthService.UserView me(@AuthenticationPrincipal Jwt jwt) { return auth.me(UUID.fromString(jwt.getSubject())); }

    @PatchMapping("/me")
    AuthService.UserView updateMe(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody UpdateProfile body) {
        return auth.updateProfile(UUID.fromString(jwt.getSubject()), body.name());
    }

    @PostMapping("/password") @ResponseStatus(HttpStatus.NO_CONTENT)
    void changePassword(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ChangePassword body) {
        auth.changePassword(UUID.fromString(jwt.getSubject()), body.currentPassword(), body.newPassword());
    }

    private void checkOrigin(String from) {
        if (!origin.equals(from)) throw new ApiException(HttpStatus.FORBIDDEN, "Request origin not allowed.");
    }

    private ResponseEntity<?> session(AuthService.Session s) {
        return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, cookie(s.refreshToken(), Duration.ofDays(14)))
            .body(Map.of("accessToken", s.accessToken(), "user", s.user()));
    }

    private String cookie(String value, Duration age) {
        return ResponseCookie.from("refresh", value).httpOnly(true).secure(secure).sameSite("Strict")
            .path("/api/v1/auth").maxAge(age).build().toString();
    }
}
