package dev.ipath.multumescu.account;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "app_user", schema = "multumescu")
class AccountProfileEntity {
    @Id
    UUID id;
    @Column(name = "identity_email")
    String email;
    String contactEmail;
    @Column(updatable = false)
    String displayName;
    String firstName;
    String lastName;
    String phone;
    String street;
    String streetNumber;
    String addressLocality;
    String addressDetails;
    boolean profileRewardAwarded;
    @Column(updatable = false)
    boolean administrator;

    protected AccountProfileEntity() {}

    AccountProfiles.Profile profile() {
        return new AccountProfiles.Profile(contactEmail == null ? email : contactEmail, new AccountProfiles.Details(firstName, lastName,
                phone, street, streetNumber, addressLocality, addressDetails));
    }

    void update(AccountProfiles.Details details) {
        firstName = details.firstName();
        lastName = details.lastName();
        phone = details.phone();
        street = details.street();
        streetNumber = details.streetNumber();
        addressLocality = details.locality();
        addressDetails = details.addressDetails();
    }
}
