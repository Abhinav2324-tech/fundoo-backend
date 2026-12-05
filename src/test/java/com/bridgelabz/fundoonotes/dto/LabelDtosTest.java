/*
 * Checks the validation and response fields used for label administration.
 */
package com.bridgelabz.fundoonotes.dto;

import com.bridgelabz.fundoonotes.FundooNotesApplicationTest.TestMailSender;
import com.bridgelabz.fundoonotes.dto.LabelDtos.*;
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

class LabelDtosTest {

    private boolean valid(Object request) {
        // Use the same Jakarta validator as the API input boundary.
        try (var factory = jakarta.validation.Validation.buildDefaultValidatorFactory()) {
            return factory.getValidator().validate(request).isEmpty();
        }
    }

    @Test
    void acceptsAValidName() {
        // Validate a name within the permitted maximum.
        assertTrue(valid(new Write("Work")));
    }

    @Test
    void rejectsABlankName() {
        // Reject a label made up of only whitespace.
        assertFalse(valid(new Write(" ")));
    }

    @Test
    void rejectsAnOverlongName() {
        // Apply the maximum input length.
        assertFalse(valid(new Write("a".repeat(61))));
    }

    @Test
    void rejectsANonpositiveAssignmentId() {
        // Assigned labels must reference valid positive identifiers.
        assertFalse(valid(new Assignment(Set.of(0L))));
    }

    @Test
    void preservesTheViewIdentifierAndName() {
        // Return a usable ID and visible label when rendering a response.
        var view = new View(7L, "Work");
        assertEquals(7L, view.id());
        assertEquals("Work", view.name());
    }
}
