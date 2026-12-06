package dev.ipath.multumescu.account;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class TransactionalEmailRecovery implements EmailRecovery {
    private final EmailCredentials credentials;
    private final RecoveryLinkDelivery delivery;

    TransactionalEmailRecovery(EmailCredentials credentials, RecoveryLinkDelivery delivery) {
        this.credentials = credentials;
        this.delivery = delivery;
    }

    public void register(String email, String passwordHash, String token, String tokenHash) {
        if (credentials.register(email, passwordHash, tokenHash)) delivery.send(email, "confirm", token);
    }

    public void forgot(String email, String token, String tokenHash) {
        if (credentials.requestReset(email, tokenHash)) delivery.send(email, "reset", token);
    }
}

