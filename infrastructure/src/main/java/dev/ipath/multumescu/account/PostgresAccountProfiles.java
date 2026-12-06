package dev.ipath.multumescu.account;

import dev.ipath.multumescu.wallet.CreditRuleSettings;
import dev.ipath.multumescu.wallet.WalletEntryEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import java.util.UUID;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
class PostgresAccountProfiles implements AccountProfiles {
    @PersistenceContext
    private EntityManager entities;
    private final CreditRuleSettings rules;

    PostgresAccountProfiles(CreditRuleSettings rules) {
        this.rules = rules;
    }

    @Override
    public Profile get(UUID accountId) {
        return entities.find(AccountProfileEntity.class, accountId).profile();
    }

    @Override
    @Transactional
    public void recordIdentityEmail(UUID accountId, String email) {
        entities.find(AccountProfileEntity.class, accountId, LockModeType.PESSIMISTIC_WRITE).email = email;
    }

    @Override
    @Transactional
    public Profile update(UUID accountId, Details details, String contactEmail) {
        var account = entities.find(AccountProfileEntity.class, accountId, LockModeType.PESSIMISTIC_WRITE);
        account.update(details);
        if (contactEmail != null) account.contactEmail = contactEmail;
        var profile = account.profile();
        if (profile.complete() && !account.profileRewardAwarded) {
            var current = rules.current();
            if (current.profileEnabled() && current.profileAmount() > 0) {
                account.profileRewardAwarded = true;
                entities.persist(new WalletEntryEntity(UUID.randomUUID(), accountId, current.profileAmount(), dev.ipath.multumescu.wallet.WalletOperation.PROFILE_REWARD, accountId, null, null));
            }
        }
        return profile;
    }
}
