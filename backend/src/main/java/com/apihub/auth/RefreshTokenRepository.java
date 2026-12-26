package com.apihub.auth;

import java.time.Instant;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, UUID> {
    Optional<RefreshToken> findByTokenHash(String tokenHash);

    /** Returns 1 only for the caller that actually revoked it, so a token rotates once. */
    @Modifying @Query("update RefreshToken t set t.revokedAt = :now where t.id = :id and t.revokedAt is null")
    int revoke(UUID id, Instant now);

    @Modifying @Query("update RefreshToken t set t.revokedAt = :now where t.userId = :userId and t.revokedAt is null")
    void revokeAll(UUID userId, Instant now);
}
