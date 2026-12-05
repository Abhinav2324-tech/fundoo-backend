/*
 * Checks the verification email envelope, content, and transport failure handling.
 */
package com.bridgelabz.fundoonotes.service;

import com.bridgelabz.fundoonotes.FundooNotesApplicationTest.TestMailSender;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AccountMailerTest {

    private final JavaMailSender sender = mock(JavaMailSender.class);

    private final AccountMailer mailer = new AccountMailer(sender, "notes@example.com", "http://localhost:5173/", "security@example.com");

    private SimpleMailMessage message() {
        // Capture the generated message without contacting an SMTP server.
        var capture = org.mockito.ArgumentCaptor.forClass(SimpleMailMessage.class);
        mailer.sendVerification("mira@example.com", "123456");
        verify(sender).send(capture.capture());
        return capture.getValue();
    }

    @Test
    void sendsToTheRequestedRecipient() {
        // Inspect the dispatched email's destination.
        assertArrayEquals(new String[]{"mira@example.com"}, message().getTo());
    }

    @Test
    void usesTheConfiguredSender() {
        // Inspect the sender address used in the message envelope.
        assertEquals("notes@example.com", message().getFrom());
    }

    @Test
    void providesAVerificationSubject() {
        // Label account mail as a verification request.
        assertTrue(message().getSubject().toLowerCase(Locale.ROOT).contains("verif"));
    }

    @Test
    void includesTheVerificationValue() {
        // The caller needs the supplied verification value in the email.
        assertTrue(message().getText().contains("123456"));
    }

    @Test
    void surfacesMailTransportFailure() {
        // Translate a mail delivery failure to a retriable server response.
        doThrow(new org.springframework.mail.MailSendException("offline")).when(sender).send(any(SimpleMailMessage.class));
        assertEquals(503, assertThrows(ResponseStatusException.class, () -> mailer.sendVerification("mira@example.com", "123456")).getStatusCode().value());
    }
}
