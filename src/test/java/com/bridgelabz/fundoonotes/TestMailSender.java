/*
 * Captures mail sent by the application so tests can examine messages
 * without contacting an SMTP server.
 */
package com.bridgelabz.fundoonotes;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSenderImpl;

class TestMailSender extends JavaMailSenderImpl {
    private final List<SimpleMailMessage> messages = new CopyOnWriteArrayList<>();

    @Override
    public void send(SimpleMailMessage... sent) {
        // Exercise send and check the expected outcome.
        messages.addAll(List.of(sent));
    }

    long deliveries(String recipient, String subject) {
        // Exercise deliveries and check the expected outcome.
        return messages.stream().filter(message -> recipient.equals(message.getTo()[0])
                && subject.equals(message.getSubject())).count();
    }

    String latestTokenFor(String recipient) {
        // Exercise latest token for and check the expected outcome.
        return messages.stream().filter(message -> recipient.equals(message.getTo()[0]))
                .reduce((earlier, later) -> later).orElseThrow()
                .getText().split("#token=", 2)[1];
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class Configuration {
        @Bean
        TestMailSender testMailSender() {
            // Exercise mail sender and check the expected outcome.
            return new TestMailSender();
        }
    }
}
