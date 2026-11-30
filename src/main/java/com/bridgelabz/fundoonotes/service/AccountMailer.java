/*
 * Builds and sends account-related email messages through the configured
 * mail service.
 */
package com.bridgelabz.fundoonotes.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AccountMailer {
    private final JavaMailSender sender;
    private final String from;
    private final String webOrigin;

    public AccountMailer(JavaMailSender sender, @Value("${fundoo.mail-from}") String from,
                         @Value("${fundoo.web-origin}") String webOrigin) {
        // Store the values needed by the account mailer.
        this.sender = sender;
        this.from = from;
        this.webOrigin = webOrigin.replaceFirst("/$", "");
    }

    public void sendVerification(String email, String token) {
        send(email, "Verify your Fundoo Notes email", "Verify your email to sign in.",
                "/verify-email", token);
    }

    public void sendPasswordReset(String email, String token) {
        send(email, "Reset your Fundoo Notes password", "Use this link within 30 minutes to reset your password.",
                "/reset-password", token);
    }

    private void send(String email, String subject, String instruction, String route, String token) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(email);
        message.setSubject(subject);
        message.setText(instruction + "\n\n" + webOrigin + route + "#token=" + token);
        try {
            sender.send(message);
        } catch (MailException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Email delivery is temporarily unavailable.");
        }
    }
}
