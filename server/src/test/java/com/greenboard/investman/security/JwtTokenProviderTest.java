package com.greenboard.investman.security;

import io.jsonwebtoken.security.WeakKeyException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JwtTokenProviderTest {

    @Test
    void rejectsSecretShorterThan32Bytes() {
        assertThrows(WeakKeyException.class, () -> new JwtTokenProvider("a".repeat(31), 60_000));
    }

    @Test
    void signsAndValidatesWith32ByteSecret() {
        JwtTokenProvider provider = new JwtTokenProvider("a".repeat(32), 60_000);

        String token = provider.generateToken("alice", "tenant_x");

        assertTrue(provider.validateToken(token));
        assertEquals("alice", provider.getUsernameFromToken(token));
        assertEquals("tenant_x", provider.getTenantFromToken(token));
    }

    @Test
    void rejectsTokenSignedWithAnotherSecret() {
        String token = new JwtTokenProvider("a".repeat(32), 60_000).generateToken("alice", "tenant_x");

        assertFalse(new JwtTokenProvider("b".repeat(32), 60_000).validateToken(token));
    }
}
