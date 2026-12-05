/*
 * Checks direct and queued reminder delivery and validates message structure.
 */
package com.bridgelabz.fundoonotes.service;

import com.bridgelabz.fundoonotes.FundooNotesApplicationTest.TestMailSender;
import com.bridgelabz.fundoonotes.config.WorkerConfig;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ReminderWorkerTest {

    private static final String KEY = "7b445d07-1a59-498e-bb10-90b16efde223";

    private final ReminderService service = mock(ReminderService.class);

    private final RabbitTemplate rabbit = mock(RabbitTemplate.class);

    private void due() {
        // Present one due reminder without contacting a real broker.
        when(service.due()).thenReturn(List.of(new ReminderService.DueReminder(8L, KEY)));
    }

    @Test
    void deliversDirectlyWhenTheQueueIsDisabled() {
        // Process due reminders through the service in local mode.
        due();
        new ReminderWorker(service, rabbit, false).dispatch();
        verify(service).deliver(8L, KEY);
        verifyNoInteractions(rabbit);
    }

    @Test
    void publishesQueueMessagesWhenEnabled() {
        // Combine the note ID and key in the expected routing message.
        due();
        new ReminderWorker(service, rabbit, true).dispatch();
        verify(rabbit).convertAndSend(WorkerConfig.REMINDERS, "8:" + KEY);
    }

    @Test
    void opensNoQueueForAnEmptyCollection() {
        // Do nothing when no reminder is due.
        new ReminderWorker(service, rabbit, true).dispatch();
        verifyNoInteractions(rabbit);
    }

    @Test
    void routesAValidQueueMessage() {
        // Read a valid message and provide both fields to delivery.
        new ReminderWorker(service, rabbit, true).receive("8:" + KEY);
        verify(service).deliver(8L, KEY);
    }

    @Test
    void discardsAMalformedQueueMessage() {
        // Reject a message without a valid identifier and key.
        new ReminderWorker(service, rabbit, true).receive("invalid:message");
        verifyNoInteractions(service);
    }
}
