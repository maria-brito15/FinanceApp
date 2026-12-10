package com.financeapp.financeapp.service;

import com.financeapp.financeapp.models.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/**
 * Sends the application's transactional e-mails.
 *
 * <p>E-mail is optional: it is enabled only when {@code spring.mail.host} (env {@code MAIL_HOST})
 * is configured. When disabled, callers must not rely on delivery; see {@link #isEnabled()}.
 * Messages contain a one-time link; the secret is never logged.
 */
@Service
public class MailService {

    private static final Logger log = LoggerFactory.getLogger(MailService.class);

    private final JavaMailSender sender;
    private final String from;
    private final String frontendUrl;

    public MailService(ObjectProvider<JavaMailSender> sender,
                       @Value("${app.mail.from}") String from,
                       @Value("${app.frontend-url}") String frontendUrl) {
        this.sender = sender.getIfAvailable();
        this.from = from;
        this.frontendUrl = frontendUrl.replaceAll("/+$", "");
    }

    /** @return whether an SMTP server is configured */
    public boolean isEnabled() {
        return sender != null;
    }

    /** Sends the e-mail verification link. Delivery failures are logged, never thrown. */
    public void sendVerification(User user, String token) {
        send(user, "Confirme seu e-mail no FinanceApp",
                "Olá, " + user.getUsername() + "!\n\nConfirme seu e-mail pelo link abaixo (válido por 24 horas):\n"
                        + frontendUrl + "/verify-email?token=" + token
                        + "\n\nSe você não criou uma conta, ignore esta mensagem.");
    }

    /** Sends the password reset link. Delivery failures are logged, never thrown. */
    public void sendPasswordReset(User user, String token) {
        send(user, "Redefinição de senha do FinanceApp",
                "Olá, " + user.getUsername() + "!\n\nPara definir uma nova senha acesse (válido por 1 hora):\n"
                        + frontendUrl + "/reset-password?token=" + token
                        + "\n\nSe você não pediu a redefinição, ignore esta mensagem; sua senha não será alterada.");
    }

    private void send(User user, String subject, String body) {
        if (sender == null) {
            return;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(from);
            message.setTo(user.getEmail());
            message.setSubject(subject);
            message.setText(body);
            sender.send(message);
        } catch (MailException ex) {
            log.warn("Could not send e-mail '{}' to user {}: {}", subject, user.getId(), ex.getMessage());
        }
    }
}
