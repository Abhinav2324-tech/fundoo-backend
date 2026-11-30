/*
 * Processes reminders that have become due and coordinates their delivery.
 */
package com.bridgelabz.fundoonotes.service;

import com.bridgelabz.fundoonotes.config.WorkerConfig;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "fundoo.reminders.worker-enabled", havingValue = "true", matchIfMissing = true)
public class ReminderWorker {
    private static final Logger LOG = LoggerFactory.getLogger(ReminderWorker.class);
    private final ReminderService reminders;
    private final RabbitTemplate rabbit;
    private final boolean rabbitEnabled;

    public ReminderWorker(ReminderService reminders, RabbitTemplate rabbit,
                          @Value("${fundoo.reminders.rabbit-enabled:false}") boolean rabbitEnabled) {
        // Store the values needed by the reminder worker.
        this.reminders = reminders;
        this.rabbit = rabbit;
        this.rabbitEnabled = rabbitEnabled;
    }

    @Scheduled(fixedDelayString = "${fundoo.reminders.poll-interval:PT20S}")
    public void dispatch() {
        // Check for reminders ready for processing before handing them to the delivery queue.
        for (var reminder : reminders.due()) {
            if (rabbitEnabled) {
                try {
                    rabbit.convertAndSend(WorkerConfig.REMINDERS, reminder.noteId() + ":" + reminder.key());
                } catch (AmqpException failure) {
                    LOG.warn("Reminder queue is unavailable. Delivery will resume on the next poll.");
                    return;
                }
            } else {
                reminders.deliver(reminder.noteId(), reminder.key());
            }
        }
    }

    @RabbitListener(queues = WorkerConfig.REMINDERS, autoStartup = "${fundoo.reminders.rabbit-enabled:false}")
    public void receive(String message) {
        // Read the queued reminder information and pass it to the delivery service.
        String[] parts = message.split(":", 2);
        if (parts.length != 2) {
            LOG.warn("Discarded a malformed reminder message");
            return;
        }
        Long noteId;
        String key;
        try {
            noteId = Long.valueOf(parts[0]);
            key = UUID.fromString(parts[1]).toString();
        } catch (IllegalArgumentException invalid) {
            LOG.warn("Discarded a malformed reminder message");
            return;
        }
        reminders.deliver(noteId, key);
    }
}
