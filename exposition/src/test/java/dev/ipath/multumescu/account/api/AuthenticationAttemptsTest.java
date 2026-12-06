package dev.ipath.multumescu.account.api;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;

class AuthenticationAttemptsTest {
    @Test
    void limitsOneAddressAcrossClientIps() {
        var attempts = new AuthenticationAttempts(1, 10, 3, 10, 900, 60);
        attempts.check("login", "member@example.invalid", "127.0.0.1");
        var failure = assertThrows(ResponseStatusException.class,
                () -> attempts.check("login", "member@example.invalid", "127.0.0.2"));
        assertEquals(429, failure.getStatusCode().value());
    }

    @Test
    void limitsOneIpAcrossAddresses() {
        var attempts = new AuthenticationAttempts(10, 1, 3, 10, 900, 60);
        attempts.check("login", "first@example.invalid", "127.0.0.1");
        assertThrows(ResponseStatusException.class,
                () -> attempts.check("login", "second@example.invalid", "127.0.0.1"));
    }

    @Test
    void requiresCooldownBeforeResending() {
        var attempts = new AuthenticationAttempts(10, 100, 3, 30, 900, 60);
        attempts.check("forgot", "member@example.invalid", "127.0.0.1");
        assertThrows(ResponseStatusException.class,
                () -> attempts.check("forgot", "member@example.invalid", "127.0.0.2"));
    }
}

