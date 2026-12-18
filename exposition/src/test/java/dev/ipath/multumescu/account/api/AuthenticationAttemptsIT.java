package dev.ipath.multumescu.account.api;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Testcontainers
class AuthenticationAttemptsIT {
    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18.6");

    @Autowired JdbcTemplate jdbc;
    @Autowired PlatformTransactionManager transactions;

    @BeforeEach
    void clearAttempts() {
        jdbc.update("DELETE FROM multumescu.authentication_attempt");
    }

    @Test
    void limitsOneAddressAcrossClientIps() {
        var attempts = new AuthenticationAttempts(jdbc, transactions, 1, 10, 3, 10, 900, 60);
        attempts.check("login", "member@example.invalid", "127.0.0.1");
        var failure = assertThrows(ResponseStatusException.class,
                () -> new AuthenticationAttempts(jdbc, transactions, 1, 10, 3, 10, 900, 60)
                        .check("login", "member@example.invalid", "127.0.0.2"));
        assertEquals(429, failure.getStatusCode().value());
    }

    @Test
    void limitsOneIpAcrossAddresses() {
        var attempts = new AuthenticationAttempts(jdbc, transactions, 10, 1, 3, 10, 900, 60);
        attempts.check("login", "first@example.invalid", "127.0.0.1");
        assertThrows(ResponseStatusException.class,
                () -> attempts.check("login", "second@example.invalid", "127.0.0.1"));
    }

    @Test
    void requiresCooldownBeforeResending() {
        var attempts = new AuthenticationAttempts(jdbc, transactions, 10, 100, 3, 30, 900, 60);
        attempts.check("forgot", "member@example.invalid", "127.0.0.1");
        assertThrows(ResponseStatusException.class,
                () -> attempts.check("forgot", "member@example.invalid", "127.0.0.2"));
    }
}
