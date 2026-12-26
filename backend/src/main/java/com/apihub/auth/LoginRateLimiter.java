package com.apihub.auth;

import java.util.Locale;

/**
 * Enforces login rate limits using hashed keys so raw emails and IP addresses
 * are not stored in the counter backend.
 */
public final class LoginRateLimiter {
    public interface Store {
        boolean allow(String key, int limit, int windowSeconds);
        void reset(String key);
    }

    public static final int ACCOUNT_LIMIT = 5;
    public static final int IP_LIMIT = 20;
    public static final int WINDOW_SECONDS = 300;

    private final Store store;
    private final int accountLimit;
    private final int ipLimit;
    private final int windowSeconds;

    public LoginRateLimiter(Store store) {
        this(store, ACCOUNT_LIMIT, IP_LIMIT, WINDOW_SECONDS);
    }

    public LoginRateLimiter(Store store, int accountLimit, int ipLimit, int windowSeconds) {
        if (accountLimit < 1 || ipLimit < 1 || windowSeconds < 1) {
            throw new IllegalArgumentException("Rate limit thresholds and window must be positive.");
        }
        this.store = store;
        this.accountLimit = accountLimit;
        this.ipLimit = ipLimit;
        this.windowSeconds = windowSeconds;
    }

    public boolean allow(String email, String ip) {
        boolean ipAllowed = store.allow(ipKey(ip), ipLimit, windowSeconds);
        boolean accountAllowed = store.allow(accountKey(email, ip), accountLimit, windowSeconds);
        return ipAllowed && accountAllowed;
    }

    public void resetAccount(String email, String ip) {
        store.reset(accountKey(email, ip));
    }

    static String ipKey(String ip) {
        return "login:ip:" + SecureTokens.hash(normalize(ip));
    }

    static String accountKey(String email, String ip) {
        return "login:acct:" + SecureTokens.hash(normalize(email) + "\n" + normalize(ip));
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
