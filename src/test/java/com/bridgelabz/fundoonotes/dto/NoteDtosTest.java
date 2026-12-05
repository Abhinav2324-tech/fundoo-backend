/*
 * Checks validation of note inputs and the fields of an accepted draft.
 */
package com.bridgelabz.fundoonotes.dto;

import com.bridgelabz.fundoonotes.FundooNotesApplicationTest.TestMailSender;
import com.bridgelabz.fundoonotes.dto.NoteDtos.*;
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

class NoteDtosTest {

    private Set<String> check(Write input) {
        // Convert validation errors to the corresponding form field names.
        try (var factory = jakarta.validation.Validation.buildDefaultValidatorFactory()) {
            return factory.getValidator().validate(input).stream()
                    .map(error -> error.getPropertyPath().toString()).collect(java.util.stream.Collectors.toSet());
        }
    }

    @Test
    void acceptsAValidDraft() {
        // Allow ordinary title, content, and hex color values.
        assertTrue(check(new Write("Roadmap", "Draft", "#FFFFFF")).isEmpty());
    }

    @Test
    void rejectsAnOverlongTitle() {
        // Report a title over the API limit.
        assertTrue(check(new Write("a".repeat(201), null, null)).contains("title"));
    }

    @Test
    void rejectsAnOverlongBody() {
        // Report a note body over the API limit.
        assertTrue(check(new Write(null, "a".repeat(20001), null)).contains("content"));
    }

    @Test
    void rejectsAColorThatIsNotHexadecimal() {
        // Require the color format accepted by the notes API.
        assertTrue(check(new Write("Roadmap", null, "red")).contains("color"));
    }

    @Test
    void preservesAcceptedFields() {
        // Expose all submitted values as independent parts of the draft.
        var draft = new Write("Roadmap", "Draft", "#aabbcc");
        assertEquals("Roadmap", draft.title());
        assertEquals("Draft", draft.content());
        assertEquals("#aabbcc", draft.color());
    }
}
