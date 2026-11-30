/*
 * Supplies the configuration used by background worker services.
 */
package com.bridgelabz.fundoonotes.config;

import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
public class WorkerConfig {
    // These fields hold the values used by this class.
    public static final String REMINDERS = "fundoo.note-reminders";

    @Bean
    Queue remindersQueue() {
        return new Queue(REMINDERS, true);
    }
}
