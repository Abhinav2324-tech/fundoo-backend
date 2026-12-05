/*
 * Checks label creation, duplicate handling, updates, and assignment authorization.
 */
package com.bridgelabz.fundoonotes.service;

import com.bridgelabz.fundoonotes.FundooNotesApplicationTest.TestMailSender;
import com.bridgelabz.fundoonotes.model.*;
import com.bridgelabz.fundoonotes.repository.*;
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

class LabelServiceTest {

    private final Label label = new Label(7L, "Work");

    private final LabelRepository store = mock(LabelRepository.class);

    private final LabelService service = new LabelService(store);

    @Test
    void listsLabelsAsPublicViews() {
        // Map stored labels to the representation used by controllers.
        when(store.findByOwnerIdOrderByNameKeyAsc(7L)).thenReturn(List.of(label));
        assertEquals("Work", service.list(7L).get(0).name());
    }

    @Test
    void normalizesANameOnCreation() {
        // Persist the generated label after applying name rules.
        when(store.saveAndFlush(any(Label.class))).thenAnswer(call -> call.getArgument(0));
        assertEquals("Work", service.create(7L, " Work ").name());
    }

    @Test
    void reportsDuplicateNameConflict() {
        // Return the same conflict the API uses for duplicate labels.
        when(store.saveAndFlush(any(Label.class))).thenThrow(new org.springframework.dao.DataIntegrityViolationException("duplicate"));
        assertEquals(409, assertThrows(ResponseStatusException.class, () -> service.create(7L, "Work")).getStatusCode().value());
    }

    @Test
    void renamesAnOwnedLabel() {
        // Resolve the old label using both IDs before applying a new name.
        when(store.findByOwnerIdAndId(7L, 8L)).thenReturn(Optional.of(label));
        when(store.saveAndFlush(label)).thenReturn(label);
        assertEquals("Home", service.rename(7L, 8L, "Home").name());
    }

    @Test
    void rejectsAssignmentOfUnavailableLabels() {
        // A partial lookup cannot assign IDs the account does not own.
        when(store.findByOwnerIdAndIdInOrderById(7L, Set.of(8L, 9L))).thenReturn(List.of(label));
        assertEquals(404, assertThrows(ResponseStatusException.class, () -> service.resolveForAssignment(7L, Set.of(8L, 9L))).getStatusCode().value());
    }
}
