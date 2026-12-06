package dev.ipath.multumescu.account;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "email_credential", schema = "multumescu")
class EmailCredentialEntity {
    @Id String email;
    UUID accountId;
    String passwordHash;
    long sessionVersion;
    String verificationHash;
    Instant verificationExpiresAt;
    String resetHash;
    Instant resetExpiresAt;

    protected EmailCredentialEntity() {}
}
