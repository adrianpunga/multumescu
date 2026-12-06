package dev.ipath.multumescu.wallet;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.security.Principal;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/admin/credit-rules")
class CreditRulesController {
    private final CreditRuleSettings rules;

    CreditRulesController(CreditRuleSettings rules) {
        this.rules = rules;
    }

    record Update(@NotNull Boolean publicationEnabled, @NotNull @PositiveOrZero @Max(Integer.MAX_VALUE) Long publicationAmount,
                  @NotNull Boolean welcomeEnabled, @NotNull @PositiveOrZero @Max(Integer.MAX_VALUE) Long welcomeAmount, @NotNull Boolean profileEnabled, @NotNull @PositiveOrZero @Max(Integer.MAX_VALUE) Long profileAmount) {}

    @GetMapping
    CreditRuleSettings.Rules current(Principal principal) {
        administrator(principal);
        return rules.current();
    }

    @GetMapping("/history")
    Object history(Principal principal) {
        administrator(principal);
        return rules.history();
    }

    @PutMapping
    CreditRuleSettings.Rules update(Principal principal, @Valid @RequestBody Update update) {
        return rules.update(administrator(principal), new CreditRuleSettings.Rules(update.publicationEnabled(),
                update.publicationAmount(), update.welcomeEnabled(), update.welcomeAmount(), update.profileEnabled(), update.profileAmount()));
    }

    private UUID administrator(Principal principal) {
        var account = UUID.fromString(principal.getName());
        if (!rules.isAdministrator(account)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        return account;
    }
}