package dev.ipath.multumescu.account;

import java.util.UUID;

public interface AccountProvisioning {

    default UUID findOrCreate(String verifiedIssuer, String verifiedSubject) {
        return findOrCreate(verifiedIssuer, verifiedSubject, null);
    }

    UUID findOrCreate(String verifiedIssuer, String verifiedSubject, String displayName);
}
