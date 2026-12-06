package dev.ipath.multumescu.wallet;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CreditRules implements CreditRuleSettings {
    @PersistenceContext
    private EntityManager entities;
    private final long publicationDefault;

    public CreditRules(
            @Value("${multumescu.wallet.publication-reward:${MULTUMESCU_WALLET_PUBLICATION_REWARD:10}}") long publicationDefault) {
        if (publicationDefault < 0) throw new IllegalArgumentException("Publication reward must be nonnegative.");
        this.publicationDefault = publicationDefault;
    }

    @Transactional
    public void grantLocalAdministrator(UUID account) {
        entities.createQuery("UPDATE AccountProfileEntity SET administrator = true WHERE id = :id")
                .setParameter("id", account).executeUpdate();
    }

    public boolean isAdministrator(UUID account) {
        return entities.createQuery("SELECT a.administrator FROM AccountProfileEntity a WHERE a.id = :id", Boolean.class)
                .setParameter("id", account).getResultList().stream().findFirst().orElse(false);
    }

    public Rules current() {
        return entities.find(CreditRulesEntity.class, true).snapshot(publicationDefault);
    }

    public List<Change> history() {
        return entities.createQuery("SELECT c FROM CreditRuleChangeEntity c ORDER BY c.id DESC", CreditRuleChangeEntity.class)
                .setMaxResults(50).getResultList().stream().map(CreditRuleChangeEntity::snapshot).toList();
    }

    @Transactional
    public Rules update(UUID actor, Rules next) {
        var entity = entities.find(CreditRulesEntity.class, true, LockModeType.PESSIMISTIC_WRITE);
        var previous = entity.snapshot(publicationDefault);
        if (previous.equals(next)) return previous;
        entity.update(next);
        entities.persist(new CreditRuleChangeEntity(actor, previous.toString(), next.toString()));
        return next;
    }
}
