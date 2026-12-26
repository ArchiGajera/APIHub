package com.apihub.auth;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity @Table(name = "refresh_tokens")
public class RefreshToken {
    @Id UUID id = UUID.randomUUID();
    @Column(name = "user_id") UUID userId;
    @Column(name = "token_hash", columnDefinition = "bpchar(64)") String tokenHash;
    @Column(name = "expires_at") Instant expiresAt;
    @Column(name = "revoked_at") Instant revokedAt;
}
