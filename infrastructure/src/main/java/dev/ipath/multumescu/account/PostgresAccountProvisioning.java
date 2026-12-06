package dev.ipath.multumescu.account;

import java.util.UUID;
import dev.ipath.multumescu.wallet.CreditRules;
import dev.ipath.multumescu.wallet.WalletEntryEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import org.springframework.orm.jpa.SharedEntityManagerCreator;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Repository;

@Repository
class PostgresAccountProvisioning implements AccountProvisioning {

    private final EntityManager entityManager;
    private final CreditRules rules;

    PostgresAccountProvisioning(EntityManagerFactory entityManagerFactory, CreditRules rules) {
        this.rules = rules;
        this.entityManager = SharedEntityManagerCreator.createSharedEntityManager(entityManagerFactory);
    }

    @Override
    @Transactional
    public UUID findOrCreate(String verifiedIssuer, String verifiedSubject, String displayName) {
        // Return the winning account ID even when a concurrent login created it first.
        var proposedId = UUID.randomUUID();
        var accountId = (UUID) entityManager.createNativeQuery("""
                INSERT INTO multumescu.app_user (id, identity_issuer, identity_subject, display_name)
                VALUES (:id, :issuer, :subject, :displayName)
                ON CONFLICT ON CONSTRAINT uq_app_user_external_identity
                DO UPDATE SET display_name = COALESCE(EXCLUDED.display_name, app_user.display_name)
                RETURNING id
                """)
                .setParameter("id", proposedId)
                .setParameter("issuer", verifiedIssuer)
                .setParameter("subject", verifiedSubject)
                .setParameter("displayName", displayName)
                .getSingleResult();
        if (proposedId.equals(accountId)) {
            var current = rules.current();
            if (current.welcomeEnabled() && current.welcomeAmount() > 0) {
                entityManager.persist(new WalletEntryEntity(UUID.randomUUID(), accountId, current.welcomeAmount(), dev.ipath.multumescu.wallet.WalletOperation.WELCOME_REWARD, accountId, null, null));
            }
        }
        return accountId;
    }
}
