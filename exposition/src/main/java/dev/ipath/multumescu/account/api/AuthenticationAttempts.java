package dev.ipath.multumescu.account.api;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
class AuthenticationAttempts {
    private final JdbcTemplate jdbc;
    private final TransactionTemplate transaction;
    private final int loginPerAddress;
    private final int loginPerIp;
    private final int recoveryPerAddress;
    private final int recoveryPerIp;
    private final long duration;
    private final long cooldown;

    AuthenticationAttempts(JdbcTemplate jdbc, PlatformTransactionManager transactions,
            @Value("${multumescu.auth.limits.login-per-address:10}") int loginPerAddress,
            @Value("${multumescu.auth.limits.login-per-ip:100}") int loginPerIp,
            @Value("${multumescu.auth.limits.recovery-per-address:3}") int recoveryPerAddress,
            @Value("${multumescu.auth.limits.recovery-per-ip:30}") int recoveryPerIp,
            @Value("${multumescu.auth.limits.window-seconds:900}") long windowSeconds,
            @Value("${multumescu.auth.limits.resend-seconds:60}") long cooldownSeconds) {
        if (loginPerAddress < 1 || loginPerIp < 1 || recoveryPerAddress < 1 || recoveryPerIp < 1
                || windowSeconds < 1 || cooldownSeconds < 1) throw new IllegalArgumentException("Authentication limits must be positive.");
        this.loginPerAddress = loginPerAddress;
        this.loginPerIp = loginPerIp;
        this.recoveryPerAddress = recoveryPerAddress;
        this.recoveryPerIp = recoveryPerIp;
        this.jdbc = jdbc;
        transaction = new TransactionTemplate(transactions);
        duration = windowSeconds;
        cooldown = cooldownSeconds;
    }

    void check(String action, String address, String remoteIp) {
        boolean recovery = action.equals("register") || action.equals("forgot");
        boolean accepted = Boolean.TRUE.equals(transaction.execute(status -> {
            // Preserve the shared cap and the order in which the buckets are charged.
            jdbc.execute("SELECT pg_advisory_xact_lock(1820561)");
            jdbc.update("DELETE FROM multumescu.authentication_attempt WHERE expires_at <= CURRENT_TIMESTAMP");
            if (jdbc.queryForObject("SELECT count(*) FROM multumescu.authentication_attempt", Long.class)
                    >= 20_000) return false;
            if (!take(action + ":ip:" + remoteIp, recovery ? recoveryPerIp : loginPerIp, duration)) {
                return false;
            }
            if (address == null) return true;
            if (!take(action + ":address:" + address,
                    recovery ? recoveryPerAddress : loginPerAddress, duration)) return false;
            return !recovery || take(action + ":resend:" + address, 1, cooldown);
        }));
        if (!accepted) throw limited();
    }

    private boolean take(String key, int limit, long seconds) {
        return jdbc.update("""
                INSERT INTO multumescu.authentication_attempt (bucket_key, attempts, expires_at)
                VALUES (encode(sha256(convert_to(?, 'UTF8')), 'hex'), 1,
                        CURRENT_TIMESTAMP + (? * INTERVAL '1 second'))
                ON CONFLICT (bucket_key) DO UPDATE SET attempts = authentication_attempt.attempts + 1
                WHERE authentication_attempt.attempts < ?
                """, key, seconds, limit) == 1;
    }

    private static ResponseStatusException limited() {
        return new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                "Prea multe încercări. Așteaptă câteva minute și încearcă din nou.");
    }
}

