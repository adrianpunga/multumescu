package dev.ipath.multumescu.wallet;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public interface CreditRuleSettings {
    record Rules(boolean publicationEnabled, long publicationAmount, boolean welcomeEnabled, long welcomeAmount, boolean profileEnabled, long profileAmount) {}
    record Change(UUID actorId, OffsetDateTime changedAt, String previousRules, String newRules) {}

    void grantLocalAdministrator(UUID account);
    boolean isAdministrator(UUID account);
    Rules current();
    List<Change> history();
    Rules update(UUID actor, Rules next);
}