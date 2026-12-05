/*
 * Checks that the reminder queue survives restarts and remains accessible to workers.
 */
package com.bridgelabz.fundoonotes.config;

import com.bridgelabz.fundoonotes.FundooNotesApplicationTest.TestMailSender;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class WorkerConfigTest {

    private final org.springframework.amqp.core.Queue queue = new WorkerConfig().remindersQueue();

    @Test
    void registersTheExpectedQueueName() {
        // Use the shared name expected by publishers and listeners.
        assertEquals(WorkerConfig.REMINDERS, queue.getName());
    }

    @Test
    void makesTheQueueDurable() {
        // Durability keeps the declared queue across restarts.
        assertTrue(queue.isDurable());
    }

    @Test
    void allowsMultipleConsumers() {
        // The queue must be available to different worker processes.
        assertFalse(queue.isExclusive());
    }

    @Test
    void retainsTheQueueWithoutConsumers() {
        // Temporary inactivity should not remove the queue.
        assertFalse(queue.isAutoDelete());
    }

    @Test
    void usesDefaultBrokerArguments() {
        // Declare the queue without extra broker policies.
        assertTrue(queue.getArguments().isEmpty());
    }
}
