/*
 * Checks that HTTP label operations forward the active account and input.
 */
package com.bridgelabz.fundoonotes.controller;

import com.bridgelabz.fundoonotes.FundooNotesApplicationTest.TestMailSender;
import com.bridgelabz.fundoonotes.dto.LabelDtos.*;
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

class LabelControllerTest {

    private final LabelService service = mock(LabelService.class);

    private final LabelController controller = new LabelController(service);

    @Test
    void listsTheCurrentAccountsLabels() {
        // Preserve the service list returned for the authenticated account.
        var expected = List.of(new View(8L, "Work"));
        when(service.list(7L)).thenReturn(expected);
        assertSame(expected, controller.list(7L));
    }

    @Test
    void createsWithTheSubmittedName() {
        // Pass the authenticated account and chosen name to creation.
        controller.create(7L, new Write("Work"));
        verify(service).create(7L, "Work");
    }

    @Test
    void returnsTheCreatedLabel() {
        // Preserve the public label representation from the service.
        var expected = new View(8L, "Work");
        when(service.create(7L, "Work")).thenReturn(expected);
        assertSame(expected, controller.create(7L, new Write("Work")));
    }

    @Test
    void renamesOnlyTheSpecifiedLabel() {
        // Forward the owner, label ID, and new name together.
        controller.rename(7L, 8L, new Write("Home"));
        verify(service).rename(7L, 8L, "Home");
    }

    @Test
    void deletesTheSelectedLabel() {
        // Use the current owner's ID when delegating removal.
        controller.delete(7L, 8L);
        verify(service).delete(7L, 8L);
    }
}
