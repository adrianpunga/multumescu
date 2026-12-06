package dev.ipath.multumescu.account;

public interface EmailRecovery {
    void register(String email, String passwordHash, String token, String tokenHash);
    void forgot(String email, String token, String tokenHash);
}

