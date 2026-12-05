/*
 * Checks name normalization, ownership, and model updates.
 */
package com.bridgelabz.fundoonotes.model;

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

class LabelTest {

    private final Label label = new Label(7L, "Work");

    @Test
    void trimsTheName() {
        // Strip surrounding space while preserving visible capitalization.
        assertEquals("Work", new Label(7L, " Work ").getName());
    }

    @Test
    void storesTheNormalizedNameKey() {
        // Use the case-insensitive key for lookup and uniqueness.
        assertEquals("work", ReflectionTestUtils.getField(label, "nameKey"));
    }

    @Test
    void keepsTheOwnerIdentity() {
        // Retain the account ID used by queries.
        assertEquals(7L, ReflectionTestUtils.getField(label, "ownerId"));
    }

    @Test
    void startsWithoutAPersistedId() {
        // Leave database identity generation to persistence.
        assertNull(label.getId());
    }

    @Test
    void updatesBothNameAndNameKey() {
        // A rename updates the display and lookup forms together.
        label.rename(" Home ");
        assertEquals("Home", label.getName());
        assertEquals("home", ReflectionTestUtils.getField(label, "nameKey"));
    }
}
