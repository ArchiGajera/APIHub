package com.apihub.auth;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class SecureTokensTest {
    @Test void tokensAreLongAndUnique() {
        var a = SecureTokens.generate();
        assertEquals(43, a.length());
        assertNotEquals(a, SecureTokens.generate());
    }
    @Test void hashMatchesKnownSha256() {
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", SecureTokens.hash("abc"));
    }
}
