package dev.ipath.multumescu.account;

public interface RecoveryLinkDelivery {
    void send(String email, String action, String token);
}

