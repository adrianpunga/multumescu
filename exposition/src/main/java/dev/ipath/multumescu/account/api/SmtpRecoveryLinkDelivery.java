package dev.ipath.multumescu.account.api;

import dev.ipath.multumescu.account.RecoveryLinkDelivery;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.http.HttpStatus;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
class SmtpRecoveryLinkDelivery implements RecoveryLinkDelivery {
    private final ObjectProvider<JavaMailSender> mail;
    private final boolean local;
    private final String publicUrl;
    private final String sender;

    SmtpRecoveryLinkDelivery(ObjectProvider<JavaMailSender> mail, Environment environment,
            @Value("${multumescu.auth.public-url:http://127.0.0.1:18082}") String publicUrl,
            @Value("${multumescu.auth.sender:}") String sender) {
        this.mail = mail;
        this.local = environment.acceptsProfiles(Profiles.of("local-test"));
        this.publicUrl = publicUrl.replaceAll("/+$", "");
        this.sender = sender;
    }

    public void send(String email, String action, String token) {
        String link = publicUrl + "/#/auth/" + action + "/" + token;
        JavaMailSender transport = mail.getIfAvailable();
        if (transport == null || sender.isBlank()) {
            if (!local) throw unavailable();
            org.slf4j.LoggerFactory.getLogger(getClass()).info("Local email link: {}", link);
            return;
        }
        var message = new SimpleMailMessage();
        message.setFrom(sender);
        message.setTo(email);
        message.setSubject(action.equals("confirm") ? "Confirmă contul Multumescu" : "Resetează parola Multumescu");
        message.setText("Deschide linkul în următoarele 30 de minute: " + link);
        try {
            transport.send(message);
        } catch (MailException failure) {
            throw unavailable();
        }
    }

    private static ResponseStatusException unavailable() {
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "E-mailul nu a putut fi trimis. Încearcă din nou mai târziu.");
    }
}

