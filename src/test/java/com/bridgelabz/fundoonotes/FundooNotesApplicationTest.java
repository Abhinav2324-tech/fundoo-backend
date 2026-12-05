/*
 * Checks the running Spring application and provides an in-memory mail fixture.
 */
package com.bridgelabz.fundoonotes;

import java.time.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@SpringBootTest
public class FundooNotesApplicationTest {

    @Test
    void contextLoads() {
    }
    @org.springframework.beans.factory.annotation.Autowired
    private org.springframework.context.ApplicationContext context;
    @Test
    void exposesTheAccountApi() {
        // Retrieve the account controller from the running application.
        assertNotNull(context.getBean(com.bridgelabz.fundoonotes.controller.AuthController.class));
    }
    @Test
    void createsAnApplicationClock() {
        // Check that account operations can use the application's clock.
        assertNotNull(context.getBean(Clock.class).instant());
    }
    @Test
    void createsAPasswordEncoder() {
        // The configured application can protect passwords before persistence.
        var encoder = context.getBean(org.springframework.security.crypto.password.PasswordEncoder.class);
        var hash = encoder.encode("long test password");
        assertTrue(encoder.matches("long test password", hash));
    }
    @Test
    void registersTheAccountRepository() {
        // Boot includes the Spring Data repository needed by registration.
        assertNotNull(context.getBean(com.bridgelabz.fundoonotes.repository.AccountRepository.class));
    }

    public static class TestMailSender extends JavaMailSenderImpl {
        private final List<SimpleMailMessage> messages = new CopyOnWriteArrayList<>();

        @Override
        public void send(SimpleMailMessage... sent) {
            messages.addAll(List.of(sent));
        }

        public long deliveries(String recipient, String subject) {
            return messages.stream().filter(message -> recipient.equals(message.getTo()[0])
                    && subject.equals(message.getSubject())).count();
        }

        public String latestCodeFor(String recipient) {
            return messages.stream().filter(message -> recipient.equals(message.getTo()[0]))
                    .reduce((earlier, later) -> later).orElseThrow()
                    .getText().split("Your one-time code: ", 2)[1].lines().findFirst().orElseThrow();
        }

        @TestConfiguration(proxyBeanMethods = false)
        public static class Configuration {
            @Bean
            TestMailSender testMailSender() {
                return new TestMailSender();
            }
        }
    }
}
