package dev.ipath.multumescu.account;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional
class PostgresEmailCredentials implements EmailCredentials {
    @PersistenceContext
    private EntityManager entities;
    private final AccountProvisioning accounts;
    private final AccountProfiles profiles;
    private final org.springframework.context.ApplicationEventPublisher events;

    PostgresEmailCredentials(AccountProvisioning accounts, AccountProfiles profiles, org.springframework.context.ApplicationEventPublisher events) {
        this.events = events;
        this.accounts = accounts;
        this.profiles = profiles;
    }

    public boolean register(String email, String passwordHash, String tokenHash) {
        // An absent credential cannot be row-locked. Upsert serializes first registrations for one email.
        return entities.createNativeQuery("""
                INSERT INTO multumescu.email_credential (email, password_hash, verification_hash, verification_expires_at)
                VALUES (:email, :password, :token, :expires)
                ON CONFLICT (email) DO UPDATE SET password_hash = EXCLUDED.password_hash,
                    verification_hash = EXCLUDED.verification_hash,
                    verification_expires_at = EXCLUDED.verification_expires_at
                WHERE email_credential.account_id IS NULL
                """).setParameter("email", email).setParameter("password", passwordHash)
                .setParameter("token", tokenHash).setParameter("expires", Instant.now().plus(30, ChronoUnit.MINUTES))
                .executeUpdate() == 1;
    }

    public boolean requestReset(String email, String tokenHash) {
        return entities.createQuery("""
                UPDATE EmailCredentialEntity SET resetHash = :token, resetExpiresAt = :expires
                WHERE email = :email AND accountId IS NOT NULL
                """).setParameter("token", tokenHash).setParameter("expires", Instant.now().plus(30, ChronoUnit.MINUTES))
                .setParameter("email", email).executeUpdate() == 1;
    }

    public boolean verify(String tokenHash) {
        var candidates = entities.createQuery("""
                SELECT c FROM EmailCredentialEntity c WHERE c.verificationHash = :token
                AND c.verificationExpiresAt > :now AND c.accountId IS NULL
                """, EmailCredentialEntity.class).setParameter("token", tokenHash)
                .setParameter("now", Instant.now()).setLockMode(LockModeType.PESSIMISTIC_WRITE).getResultList();
        if (candidates.isEmpty()) return false;
        var credential = candidates.getFirst();
        credential.accountId = accounts.findOrCreate("urn:multumescu:email", credential.email);
        profiles.recordIdentityEmail(credential.accountId, credential.email);
        credential.verificationHash = null;
        credential.verificationExpiresAt = null;
        return true;
    }

    public boolean reset(String tokenHash, String passwordHash) {
        var candidates = entities.createQuery("""
                SELECT c FROM EmailCredentialEntity c WHERE c.resetHash = :token AND c.resetExpiresAt > :now
                """, EmailCredentialEntity.class).setParameter("token", tokenHash)
                .setParameter("now", Instant.now()).setLockMode(LockModeType.PESSIMISTIC_WRITE).getResultList();
        if (candidates.isEmpty()) return false;
        var credential = candidates.getFirst();
        credential.passwordHash = passwordHash;
        credential.sessionVersion++;
        credential.resetHash = null;
        credential.resetExpiresAt = null;
        events.publishEvent(new PasswordChanged(credential.accountId));
        return true;
    }

    @Transactional(readOnly = true)
    public boolean sessionIsCurrent(java.util.UUID accountId, long version) {
        return entities.createQuery("""
                SELECT count(c) FROM EmailCredentialEntity c
                WHERE c.accountId = :account AND c.sessionVersion = :version
                """, Long.class).setParameter("account", accountId).setParameter("version", version).getSingleResult() == 1;
    }
    @Transactional(readOnly = true)
    public Optional<Credential> findVerified(String email) {
        return entities.createQuery("""
                SELECT c FROM EmailCredentialEntity c WHERE c.email = :email AND c.accountId IS NOT NULL
                """, EmailCredentialEntity.class).setParameter("email", email).getResultList().stream()
                .map(c -> new Credential(c.accountId, c.passwordHash, c.sessionVersion)).findFirst();
    }
}
