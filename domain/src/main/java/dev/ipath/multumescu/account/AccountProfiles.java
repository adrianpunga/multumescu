package dev.ipath.multumescu.account;

import java.util.UUID;

public interface AccountProfiles {
    record Details(String firstName, String lastName, String phone, String street,
                   String streetNumber, String locality, String addressDetails) {}

    record Profile(String email, Details details) {
        public boolean canPublish() {
            return present(email, details.firstName(), details.lastName());
        }

        public boolean complete() {
            return canPublish() && present(details.phone(), details.street(),
                    details.streetNumber(), details.locality());
        }

        private static boolean present(String... values) {
            for (String value : values) {
                if (value == null || value.isBlank()) return false;
            }
            return true;
        }
    }

    void recordIdentityEmail(UUID accountId, String email);
    Profile get(UUID accountId);
    Profile update(UUID accountId, Details details, String contactEmail);
}