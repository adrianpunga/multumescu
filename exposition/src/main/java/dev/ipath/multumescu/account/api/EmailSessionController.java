package dev.ipath.multumescu.account.api;

import dev.ipath.multumescu.account.EmailCredentials;
import dev.ipath.multumescu.account.EmailRecovery;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import java.util.Locale;

import org.springframework.http.HttpStatus;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/auth/email")
class EmailSessionController {
    private final EmailCredentials credentials;
    private final EmailRecovery recovery;
    private final AuthenticationAttempts attempts;
    private final SecureRandom random = new SecureRandom();
    private final Pbkdf2PasswordEncoder passwords = Pbkdf2PasswordEncoder.defaultsForSpringSecurity_v5_8();
    private final String dummyHash = passwords.encode(java.util.UUID.randomUUID().toString());
    private final HttpSessionSecurityContextRepository sessions = new HttpSessionSecurityContextRepository();

    EmailSessionController(EmailCredentials credentials, EmailRecovery recovery,
            AuthenticationAttempts attempts) {
        this.credentials = credentials;
        this.recovery = recovery;
        this.attempts = attempts;
    }

    record Login(@NotBlank @Email @Size(max = 254) String email, @NotBlank @Size(min = 12, max = 128) String password) {}
    record Address(@NotBlank @Email @Size(max = 254) String email) {}
    record Token(@NotBlank @Size(min = 43, max = 43) String token) {}
    record Reset(@NotBlank @Size(min = 43, max = 43) String token,
                 @NotBlank @Size(min = 12, max = 128) String password) {}

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void register(@Valid @RequestBody Login data, HttpServletRequest request) {
        String email = normalize(data.email());
        String token = token();
        attempts.check("register", email, request.getRemoteAddr());
        recovery.register(email, passwords.encode(data.password()), token, digest(token));
    }

    @PostMapping("/forgot")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void forgot(@Valid @RequestBody Address data, HttpServletRequest request) {
        String email = normalize(data.email());
        String token = token();
        attempts.check("forgot", email, request.getRemoteAddr());
        recovery.forgot(email, token, digest(token));
    }

    @PostMapping("/verify")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void verify(@Valid @RequestBody Token data, HttpServletRequest request) {
        attempts.check("verify", null, request.getRemoteAddr());
        if (!credentials.verify(digest(data.token()))) throw invalidLink();
    }

    @PostMapping("/reset")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void reset(@Valid @RequestBody Reset data, HttpServletRequest request) {
        attempts.check("reset", null, request.getRemoteAddr());
        if (!credentials.reset(digest(data.token()), passwords.encode(data.password()))) throw invalidLink();
    }

    @PostMapping("/login")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void login(@Valid @RequestBody Login data, HttpServletRequest request, HttpServletResponse response) {
        attempts.check("login", normalize(data.email()), request.getRemoteAddr());
        var credential = credentials.findVerified(normalize(data.email()));
        boolean matches = passwords.matches(data.password(), credential.map(EmailCredentials.Credential::passwordHash).orElse(dummyHash));
        if (!matches || credential.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Date de conectare incorecte sau e-mail neconfirmat.");
        }
        if (request.getSession(false) != null) request.getSession(false).invalidate();
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                credential.get().accountId().toString(), null, List.of()));
        request.getSession().setAttribute(EmailSessionVersionFilter.VERSION_ATTRIBUTE, credential.get().sessionVersion());
        sessions.saveContext(context, request, response);
    }

    private String token() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String digest(String token) {
        try {
            return Base64.getEncoder().encodeToString(MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException failure) {
            throw new IllegalStateException(failure);
        }
    }

    private static String normalize(String email) {
        return email.toLowerCase(Locale.ROOT);
    }

    private static ResponseStatusException invalidLink() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, "Linkul este invalid sau a expirat.");
    }
}