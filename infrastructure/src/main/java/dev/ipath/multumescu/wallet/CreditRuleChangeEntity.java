package dev.ipath.multumescu.wallet;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "credit_rule_change", schema = "multumescu")
class CreditRuleChangeEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    UUID actorId;
    OffsetDateTime changedAt;
    String previousRules;
    String newRules;

    protected CreditRuleChangeEntity() {}

    CreditRuleChangeEntity(UUID actorId, String previousRules, String newRules) {
        this.actorId = actorId;
        this.changedAt = OffsetDateTime.now();
        this.previousRules = previousRules;
        this.newRules = newRules;
    }

    CreditRuleSettings.Change snapshot() {
        return new CreditRuleSettings.Change(actorId, changedAt, previousRules, newRules);
    }
}
