package com.apihub.auth;

import com.apihub.common.ApiException;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    public record UserView(UUID id, String name, String email, String role) {}
    public record Session(String accessToken, String refreshToken, UserView user) {}

    private final UserRepository users;
    private final RefreshTokenRepository tokens;
    private final PasswordEncoder encoder;
    private final JwtEncoder jwt;
    private final String dummyHash;

    AuthService(UserRepository users, RefreshTokenRepository tokens, PasswordEncoder encoder, JwtEncoder jwt) {
        this.users = users; this.tokens = tokens; this.encoder = encoder; this.jwt = jwt;
        this.dummyHash = encoder.encode("timing-equaliser");
    }

    @Transactional
    public void register(String name, String email, String password, String role) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72)
            throw new ApiException(HttpStatus.BAD_REQUEST, "Password is too long.");
        var user = new User();
        user.name = name.trim();
        user.email = email.toLowerCase(Locale.ROOT);
        user.passwordHash = encoder.encode(password);
        user.roleIds.add((short) ("PROVIDER".equals(role) ? 2 : 3));
        try {
            users.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            throw new ApiException(HttpStatus.CONFLICT, "That email is already registered.");
        }
    }

    @Transactional
    public Session login(String email, String password) {
        var user = users.findByEmailIgnoreCase(email).orElse(null);
        boolean ok = encoder.matches(password, user == null ? dummyHash : user.passwordHash);
        if (user == null || !ok || !"ACTIVE".equals(user.status)) throw unauthorized("Wrong email or password.");
        return issue(user);
    }

    /** noRollbackFor keeps the revoke-all when a used token is replayed. */
    @Transactional(noRollbackFor = ApiException.class)
    public Session refresh(String raw) {
        var now = Instant.now();
        var token = find(raw).orElseThrow(() -> unauthorized("Please log in again."));
        if (tokens.revoke(token.id, now) == 0) {
            tokens.revokeAll(token.userId, now);
            throw unauthorized("Please log in again.");
        }
        var user = users.findById(token.userId).filter(u -> "ACTIVE".equals(u.status)).orElse(null);
        if (user == null || token.expiresAt.isBefore(now)) throw unauthorized("Please log in again.");
        return issue(user);
    }

    @Transactional
    public void logout(String raw) { find(raw).ifPresent(t -> tokens.revoke(t.id, Instant.now())); }

    public UserView me(UUID id) {
        return users.findById(id).map(this::view).orElseThrow(() -> unauthorized("Please log in again."));
    }

    @Transactional
    public UserView updateProfile(UUID id, String name) {
        String trimmed = name == null ? "" : name.trim();
        if (trimmed.isEmpty() || trimmed.length() > 100)
            throw new ApiException(HttpStatus.BAD_REQUEST, "Enter a name up to 100 characters.");
        var user = users.findById(id).filter(u -> "ACTIVE".equals(u.status))
            .orElseThrow(() -> unauthorized("Please log in again."));
        user.name = trimmed;
        return view(users.saveAndFlush(user));
    }

    @Transactional
    public void changePassword(UUID id, String currentPassword, String newPassword) {
        if (newPassword == null || newPassword.length() < 8 || newPassword.getBytes(StandardCharsets.UTF_8).length > 72)
            throw new ApiException(HttpStatus.BAD_REQUEST, "Use 8 to 72 characters for the new password.");
        var user = users.findById(id).filter(u -> "ACTIVE".equals(u.status))
            .orElseThrow(() -> unauthorized("Please log in again."));
        if (!encoder.matches(currentPassword, user.passwordHash))
            throw new ApiException(HttpStatus.BAD_REQUEST, "Current password is incorrect.");
        user.passwordHash = encoder.encode(newPassword);
        users.saveAndFlush(user);
        tokens.revokeAll(id, Instant.now());
    }

    public Optional<UUID> findIdByEmail(String email) { return users.findByEmailIgnoreCase(email).map(u -> u.id); }

    private Optional<RefreshToken> find(String raw) {
        return raw == null ? Optional.empty() : tokens.findByTokenHash(SecureTokens.hash(raw));
    }

    private Session issue(User user) {
        var now = Instant.now();
        var raw = SecureTokens.generate();
        var token = new RefreshToken();
        token.userId = user.id;
        token.tokenHash = SecureTokens.hash(raw);
        token.expiresAt = now.plus(Duration.ofDays(14));
        tokens.save(token);
        var claims = JwtClaimsSet.builder().subject(user.id.toString()).issuedAt(now)
            .expiresAt(now.plus(Duration.ofMinutes(15))).claim("roles", List.of(user.role())).build();
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        var access = jwt.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new Session(access, raw, view(user));
    }

    private UserView view(User u) { return new UserView(u.id, u.name, u.email, u.role()); }

    private static ApiException unauthorized(String message) { return new ApiException(HttpStatus.UNAUTHORIZED, message); }
}
