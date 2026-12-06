package dev.ipath.multumescu.account.api;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
class AuthenticationAttempts {
    private record Window(long startedAt, int count) {}
    private final Map<String, Window> windows = new HashMap<>();
    private final int loginPerAddress;
    private final int loginPerIp;
    private final int recoveryPerAddress;
    private final int recoveryPerIp;
    private final long duration;
    private final long cooldown;

    AuthenticationAttempts(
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
        duration = Duration.ofSeconds(windowSeconds).toNanos();
        cooldown = Duration.ofSeconds(cooldownSeconds).toNanos();
    }

    synchronized void check(String action, String address, String remoteIp) {
        long now = System.nanoTime();
        windows.entrySet().removeIf(entry -> now - entry.getValue().startedAt() >= duration);
        if (windows.size() >= 20_000) throw limited();
        boolean recovery = action.equals("register") || action.equals("forgot");
        take(action + ":ip:" + remoteIp, recovery ? recoveryPerIp : loginPerIp, now);
        if (address != null) {
            take(action + ":address:" + address, recovery ? recoveryPerAddress : loginPerAddress, now);
            if (recovery) {
                String key = action + ":resend:" + address;
                var previous = windows.get(key);
                if (previous != null && now - previous.startedAt() < cooldown) throw limited();
                windows.put(key, new Window(now, 1));
            }
        }
    }

    private void take(String key, int limit, long now) {
        var window = windows.get(key);
        if (window != null && window.count() >= limit) throw limited();
        windows.put(key, window == null ? new Window(now, 1) : new Window(window.startedAt(), window.count() + 1));
    }

    private static ResponseStatusException limited() {
        return new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                "Prea multe încercări. Așteaptă câteva minute și încearcă din nou.");
    }
}

