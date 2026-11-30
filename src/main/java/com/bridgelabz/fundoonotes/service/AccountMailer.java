/*
 * Builds and sends account-related email messages through the configured
 * mail service.
 */
package com.bridgelabz.fundoonotes.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AccountMailer {
    private static final Logger LOG = LoggerFactory.getLogger(AccountMailer.class);
    private final JavaMailSender sender;
    private final String from;
    private final String webOrigin;
    private final String adminEmail;

    public AccountMailer(JavaMailSender sender, @Value("${fundoo.mail-from}") String from,
                         @Value("${fundoo.web-origin}") String webOrigin,
                         @Value("${fundoo.admin-email:}") String adminEmail) {
        // Store the values needed by the account mailer.
        this.sender = sender;
        this.from = from;
        this.webOrigin = webOrigin.replaceFirst("/$", "");
        this.adminEmail = adminEmail.strip();
    }

    public void sendVerification(String email, String code) {
        sendCode(email, "Verify your Fundoo Notes email", "Verify your email to sign in.", "/verify-email", code);
    }

    public void sendPasswordReset(String email, String code) {
        sendCode(email, "Reset your Fundoo Notes password", "Use this code to reset your password.", "/reset-password", code);
    }

    public void sendSecurityAlert(String activity, String source, int failures, long windowMinutes) {
        // Handle the admin email empty-value check before processing the input.
        if (adminEmail.isEmpty()) return;
        try {
            sendMessage(adminEmail, "Fundoo Notes security alert",
                    "%d failed %s attempts from %s within %d minutes."
                            .formatted(failures, activity, source, windowMinutes));
        } catch (ResponseStatusException problem) {
            LOG.warn("Could not send the admin email for repeated {} failures.", activity);
        }
    }

    public void sendReminder(String email, String title) {
        String name = title.isBlank() ? "Untitled note" : title;
        sendMessage(email, "Fundoo Notes reminder", "It's time to revisit your note: " + name + "\n\n" + webOrigin);
    }

    private void sendCode(String email, String subject, String instruction, String route, String code) {
        sendMessage(email, subject, instruction + "\n\nYour one-time code: " + code
                + "\nIt expires in 10 minutes.\n\n" + webOrigin + route
                + "\n\nIf you did not request this code, ignore this email.");
    }

    private void sendMessage(String email, String subject, String body) {
        // Build the outgoing message and pass it to the configured mail sender.
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(email);
        message.setSubject(subject);
        message.setText(body);
        try {
            sender.send(message);
        } catch (MailException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Email delivery is temporarily unavailable.");
        }
    }
}
