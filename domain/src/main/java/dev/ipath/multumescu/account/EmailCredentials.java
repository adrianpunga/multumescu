package dev.ipath.multumescu.account;

import java.util.Optional;
import java.util.UUID;

public interface EmailCredentials {
    boolean register(String email, String passwordHash, String tokenHash);
    boolean requestReset(String email, String tokenHash);
    boolean verify(String tokenHash);
    boolean reset(String tokenHash, String passwordHash);
    Optional<Credential> findVerified(String email);

    boolean sessionIsCurrent(UUID accountId, long version);

    record Credential(UUID accountId, String passwordHash, long sessionVersion) {}
}