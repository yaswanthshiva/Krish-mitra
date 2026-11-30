package com.krishimitra.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {
    @Test void issuesAndParsesToken() {
        JwtService s = new JwtService("0123456789abcdef0123456789abcdef", 1);
        assertEquals(42L, s.parse(s.issue(42L)).orElseThrow());
    }
    @Test void rejectsTamperedOrForeignToken() {
        JwtService a = new JwtService("0123456789abcdef0123456789abcdef", 1);
        JwtService b = new JwtService("ffffffffffffffffffffffffffffffff", 1);
        assertTrue(b.parse(a.issue(1L)).isEmpty());
        assertTrue(a.parse("not-a-token").isEmpty());
    }
    @Test void rejectsShortSecret() {
        assertThrows(IllegalStateException.class, () -> new JwtService("short", 1));
    }
}
