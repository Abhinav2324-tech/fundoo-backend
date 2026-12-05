/*
 * Checks the running Spring application and provides an in-memory mail fixture.
 */
package com.bridgelabz.fundoonotes;

import java.time.*;
import java.time.Clock;
import java.util.*;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import javax.sql.DataSource;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@SpringBootTest
public class FundooNotesApplicationTest {

    @Autowired
    ApplicationContext context;

    @Test
    void loadsTheApplicationContext() throws Exception {
        // Check that the code loads the application context.
        assertNotNull(context.getBean(FundooNotesApplication.class));
    }

    @Test
    void configuresUtcAsTheApplicationTimeZone() throws Exception {
        // Exercise configures utc as the application time zone and check the expected outcome.
        assertEquals(java.time.ZoneOffset.UTC, context.getBean(Clock.class).getZone());
    }

    @Test
    void usesAnIsolatedTestDatabase() throws Exception {
        // Check that the code uses an isolated test database.
        try (var connection = context.getBean(DataSource.class).getConnection()) {
            assertTrue(connection.getMetaData().getURL().startsWith("jdbc:h2:mem:"));
        }
    }

    @Test
    void encodesPasswordsAndMatchesTheOriginal() throws Exception {
        // Exercise encodes passwords and matches the original and check the expected outcome.
        var encoder = context.getBean(PasswordEncoder.class);
        String digest = encoder.encode("example-test-passphrase");
        assertNotEquals("example-test-passphrase", digest);
        assertTrue(encoder.matches("example-test-passphrase", digest));
    }

    @Test
    void doesNotMatchDifferentPasswords() throws Exception {
        // Exercise does not match different passwords and check the expected outcome.
        var encoder = context.getBean(PasswordEncoder.class);
        assertFalse(encoder.matches("different-password", encoder.encode("example-test-passphrase")));
    }

    public static class TestMailSender extends JavaMailSenderImpl {
        private final List<SimpleMailMessage> messages = new CopyOnWriteArrayList<>();

        @Override
        public void send(SimpleMailMessage... sent) {
            // Exercise send and check the expected outcome.
            messages.addAll(List.of(sent));
        }

        public long deliveries(String recipient, String subject) {
            // Exercise deliveries and check the expected outcome.
            return messages.stream().filter(message -> recipient.equals(message.getTo()[0])
                    && subject.equals(message.getSubject())).count();
        }

        public String latestCodeFor(String recipient) {
            // Exercise latest code for and check the expected outcome.
            return messages.stream().filter(message -> recipient.equals(message.getTo()[0]))
                    .reduce((earlier, later) -> later).orElseThrow()
                    .getText().split("Your one-time code: ", 2)[1].lines().findFirst().orElseThrow();
        }

        @TestConfiguration(proxyBeanMethods = false)
        public static class Configuration {
            @Bean
            TestMailSender testMailSender() {
                // Exercise mail sender and check the expected outcome.
                return new TestMailSender();
            }
        }
    }
}
