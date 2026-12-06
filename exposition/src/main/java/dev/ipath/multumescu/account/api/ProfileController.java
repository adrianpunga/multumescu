package dev.ipath.multumescu.account.api;

import dev.ipath.multumescu.account.AccountProfiles;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Email;
import java.util.Locale;
import jakarta.validation.constraints.Size;
import java.security.Principal;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/profile")
class ProfileController {
    private final AccountProfiles profiles;

    ProfileController(AccountProfiles profiles) {
        this.profiles = profiles;
    }

    record Update(@NotBlank @Email @Size(max = 254) String email, @NotBlank @Size(max = 100) String firstName, @NotBlank @Size(max = 100) String lastName,
                  @Size(max = 40) String phone, @Size(max = 160) String street,
                  @Size(max = 30) String streetNumber, @Size(max = 120) String locality,
                  @Size(max = 200) String addressDetails) {}

    @GetMapping
    AccountProfiles.Profile get(Principal principal) {
        return profiles.get(UUID.fromString(principal.getName()));
    }

    @PutMapping
    AccountProfiles.Profile update(Principal principal, @Valid @RequestBody Update data) {
        return profiles.update(UUID.fromString(principal.getName()),
                new AccountProfiles.Details(data.firstName().strip(), data.lastName().strip(),
                        clean(data.phone()), clean(data.street()), clean(data.streetNumber()),
                        clean(data.locality()), clean(data.addressDetails())),
                data.email().strip().toLowerCase(Locale.ROOT));
    }

    private static String clean(String value) {
        return value == null ? "" : value.strip();
    }
}