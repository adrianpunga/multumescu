package dev.ipath.multumescu.wallet;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "credit_rules", schema = "multumescu")
class CreditRulesEntity {
    @Id
    boolean singleton;
    boolean publicationEnabled;
    Integer publicationAmount;
    boolean welcomeEnabled;
    int welcomeAmount;
    boolean profileEnabled;
    int profileAmount;

    protected CreditRulesEntity() {}

    CreditRuleSettings.Rules snapshot(long publicationDefault) {
        return new CreditRuleSettings.Rules(publicationEnabled,
                publicationAmount == null ? publicationDefault : publicationAmount,
                welcomeEnabled, welcomeAmount, profileEnabled, profileAmount);
    }

    void update(CreditRuleSettings.Rules next) {
        publicationEnabled = next.publicationEnabled();
        publicationAmount = Math.toIntExact(next.publicationAmount());
        welcomeEnabled = next.welcomeEnabled();
        welcomeAmount = Math.toIntExact(next.welcomeAmount());
        profileEnabled = next.profileEnabled();
        profileAmount = Math.toIntExact(next.profileAmount());
    }
}
