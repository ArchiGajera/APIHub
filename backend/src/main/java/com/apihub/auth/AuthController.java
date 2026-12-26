package com.apihub.auth;

import com.apihub.common.ApiException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.Duration;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/v1/auth")
public class AuthController {
    record Register(@NotBlank @Size(max = 100) String name, @NotBlank @Email @Size(max = 254) String email,
                    @NotNull @Size(min = 8, max = 72) String password, @NotNull @Pattern(regexp = "CONSUMER|PROVIDER") String role) {}
    record Login(@NotBlank String email, @NotBlank String password) {}

    private final AuthService auth;
    private final String origin;
    private final boolean secure;

    AuthController(AuthService auth, @Value("${app.origin}") String origin, @Value("${app.cookie-secure}") boolean secure) {
        this.auth = auth; this.origin = origin; this.secure = secure;
    }

    @PostMapping("/register") @ResponseStatus(HttpStatus.CREATED)
    void register(@Valid @RequestBody Register r) { auth.register(r.name(), r.email(), r.password(), r.role()); }

    @PostMapping("/login")
    ResponseEntity<?> login(@Valid @RequestBody Login r) { return session(auth.login(r.email(), r.password())); }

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
