/*
 * Checks note creation, validation, owner authorization, and updates.
 */
package com.bridgelabz.fundoonotes.service;

import com.bridgelabz.fundoonotes.FundooNotesApplicationTest.TestMailSender;
import com.bridgelabz.fundoonotes.dto.NoteDtos.*;
import com.bridgelabz.fundoonotes.model.*;
import com.bridgelabz.fundoonotes.repository.*;
import com.bridgelabz.fundoonotes.service.*;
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

class NoteServiceTest {

    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

    private final Note note = new Note(7L, "Roadmap", "Draft", "#FFFFFF", NOW);

    private final NoteRepository store = mock(NoteRepository.class);

    private final NoteService service = new NoteService(store, Clock.fixed(NOW, ZoneOffset.UTC), mock(LabelService.class));

    @Test
    void createsANormalizedNote() {
        // Trim the supplied title and return the persisted note view.
        when(store.save(any(Note.class))).thenAnswer(call -> call.getArgument(0));
        assertEquals("Roadmap", service.create(7L, new Write(" Roadmap ", "Draft", null)).title());
    }

    @Test
    void assignsTheCreatingAccount() {
        // Capture the saved note and verify its owner.
        var capture = org.mockito.ArgumentCaptor.forClass(Note.class);
        when(store.save(any(Note.class))).thenAnswer(call -> call.getArgument(0));
        service.create(7L, new Write("Roadmap", null, null));
        verify(store).save(capture.capture());
        assertEquals(7L, capture.getValue().getOwnerId());
    }

    @Test
    void rejectsAnEmptyNote() {
        // Require either title or content before insertion.
        assertEquals(400, assertThrows(ResponseStatusException.class, () -> service.create(7L, new Write(" ", " ", null))).getStatusCode().value());
        verifyNoInteractions(store);
    }

    @Test
    void reportsMissingOwnedNote() {
        // An absent or differently owned note is inaccessible.
        assertEquals(404, assertThrows(ResponseStatusException.class, () -> service.get(7L, 44L)).getStatusCode().value());
    }

    @Test
    void updatesTheLockedNote() {
        // Fetch by owner for update and read the resulting content.
        when(store.findForUpdate(44L, 7L)).thenReturn(Optional.of(note));
        assertEquals("Changed", service.update(7L, 44L, new Write("Roadmap", "Changed", null)).content());
    }
}
