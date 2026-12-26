package com.apihub.auth;

import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class LoginRateLimiterTest {
    private static final class MemoryStore implements LoginRateLimiter.Store {
        private final Map<String, Integer> counts = new HashMap<>();

        @Override
        public boolean allow(String key, int limit, int windowSeconds) {
            int next = counts.merge(key, 1, Integer::sum);
            return next <= limit;
        }

        @Override
        public void reset(String key) {
            counts.remove(key);
        }

        boolean containsRaw(String raw) {
            return counts.keySet().stream().anyMatch(k -> k.contains(raw));
        }
    }

    @Test
    void blocksAfterAccountLimitAndResetsOnSuccess() {
        var store = new MemoryStore();
        var limiter = new LoginRateLimiter(store, 3, 10, 300);
        assertTrue(limiter.allow("Alice@Example.com", "203.0.113.10"));
        assertTrue(limiter.allow(" alice@example.com ", "203.0.113.10"));
        assertTrue(limiter.allow("ALICE@EXAMPLE.COM", "203.0.113.10"));
        assertFalse(limiter.allow("alice@example.com", "203.0.113.10"));

        // Different IP for the same account is tracked separately
        assertTrue(limiter.allow("alice@example.com", "203.0.113.11"));

        limiter.resetAccount("alice@example.com", "203.0.113.10");
        assertTrue(limiter.allow("alice@example.com", "203.0.113.10"));
    }

    @Test
    void blocksAfterIpLimitAcrossAccounts() {
        var store = new MemoryStore();
        var limiter = new LoginRateLimiter(store, 5, 2, 300);
        assertTrue(limiter.allow("one@example.com", "198.51.100.7"));
        assertTrue(limiter.allow("two@example.com", "198.51.100.7"));
        assertFalse(limiter.allow("three@example.com", "198.51.100.7"));
    }

    @Test
    void hashesEmailAndIpInKeys() {
        var store = new MemoryStore();
        var limiter = new LoginRateLimiter(store, 2, 5, 300);
        limiter.allow("secret@example.com", "192.0.2.55");
        assertFalse(store.containsRaw("secret@example.com"));
        assertFalse(store.containsRaw("192.0.2.55"));
    }

    @Test
    void rejectsNonPositiveConfiguration() {
        var store = new MemoryStore();
        assertThrows(IllegalArgumentException.class, () -> new LoginRateLimiter(store, 0, 10, 300));
        assertThrows(IllegalArgumentException.class, () -> new LoginRateLimiter(store, 5, 0, 300));
        assertThrows(IllegalArgumentException.class, () -> new LoginRateLimiter(store, 5, 10, 0));
    }
}
