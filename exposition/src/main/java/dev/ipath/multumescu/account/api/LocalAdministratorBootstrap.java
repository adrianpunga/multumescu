package dev.ipath.multumescu.account.api;

import dev.ipath.multumescu.account.EmailCredentials;
import dev.ipath.multumescu.wallet.CreditRuleSettings;
import java.util.Locale;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder;

@Configuration
@Profile("local-test")
class LocalAdministratorBootstrap {
    @Bean
    ApplicationRunner localAdministrator(EmailCredentials credentials, CreditRuleSettings rules,
            @Value("${multumescu.admin.email:}") String configuredEmail,
            @Value("${multumescu.admin.password:}") String password) {
        return args -> {
            if (configuredEmail.isBlank() && password.isEmpty()) return;
            String email = configuredEmail.strip().toLowerCase(Locale.ROOT);
            if (!email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+") || email.length() > 254
                    || password.isBlank() || password.length() < 12 || password.length() > 128) {
                throw new IllegalArgumentException("Configure a valid local administrator email and a 12–128 character password.");
            }
            var existing = credentials.findVerified(email);
            if (existing.isPresent() && !rules.isAdministrator(existing.get().accountId())) {
                throw new IllegalStateException("The configured administrator email belongs to an existing member.");
            }
            var encoder = Pbkdf2PasswordEncoder.defaultsForSpringSecurity_v5_8();
            if (existing.isPresent() && encoder.matches(password, existing.get().passwordHash())) return;
            String token = UUID.randomUUID().toString();
            String hash = encoder.encode(password);
            if (existing.isPresent()) {
                credentials.requestReset(email, token);
                if (!credentials.reset(token, hash)) throw new IllegalStateException("Could not update local administrator.");
            } else {
                credentials.register(email, hash, token);
                if (!credentials.verify(token)) throw new IllegalStateException("Could not create local administrator.");
                rules.grantLocalAdministrator(credentials.findVerified(email).orElseThrow().accountId());
            }
        };
    }
}