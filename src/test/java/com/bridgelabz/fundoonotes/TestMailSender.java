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
        messages.addAll(List.of(sent));
    }

    long deliveries(String recipient, String subject) {
        return messages.stream().filter(message -> recipient.equals(message.getTo()[0])
                && subject.equals(message.getSubject())).count();
    }

    String latestCodeFor(String recipient) {
        return messages.stream().filter(message -> recipient.equals(message.getTo()[0]))
                .reduce((earlier, later) -> later).orElseThrow()
                .getText().split("Your one-time code: ", 2)[1].lines().findFirst().orElseThrow();
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class Configuration {
        @Bean
        TestMailSender testMailSender() {
            return new TestMailSender();
        }
    }
}
