/*
 * Checks database-backed workbook job lifecycle and account scoping.
 */
package com.bridgelabz.fundoonotes.repository;

import com.bridgelabz.fundoonotes.FundooNotesApplicationTest.TestMailSender;
import com.bridgelabz.fundoonotes.dto.ImportDtos.*;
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

@org.springframework.boot.test.context.SpringBootTest
@org.springframework.transaction.annotation.Transactional
class NoteImportRepositoryTest {

    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

    private final Account account = new Account("Mira", "mira@example.com", "stored-hash");

    @org.springframework.beans.factory.annotation.Autowired
    private AccountRepository accounts;

    @org.springframework.beans.factory.annotation.Autowired
    private NoteImportRepository store;

    @org.junit.jupiter.api.BeforeEach
    void createOwner() {
        // Create an owner before inserting workbook jobs with a foreign key.
        accounts.saveAndFlush(account);
    }

    private long add(String filename) {
        // Insert a job with file contents suitable for repository round trips.
        return store.create(account.getId(), filename, new byte[]{1}, NOW);
    }

    @Test
    void setsInitialStatusWhenQueued() {
        // Read back the pending status of a newly created job.
        var id = add("notes.xlsx");
        assertEquals(Status.PENDING, store.find(account.getId(), id).orElseThrow().status());
    }

    @Test
    void restrictsJobLookupToTheOwningAccount() {
        // An account cannot use another owner's job ID.
        var id = add("notes.xlsx");
        assertTrue(store.find(account.getId() + 1, id).isEmpty());
    }

    @Test
    void returnsHistoryInReverseSubmissionOrder() {
        // List the latest import before older items.
        add("first.xlsx");
        var latest = add("second.xlsx");
        assertEquals(latest, store.latest(account.getId()).get(0).id());
    }

    @Test
    void providesThePendingWorkbookToTheWorker() {
        // Read the same bytes marked ready for processing.
        var id = add("notes.xlsx");
        assertArrayEquals(new byte[]{1}, store.lockPending(id).orElseThrow().workbook());
    }

    @Test
    void storesCompletionAndStopsReturningThePendingJob() {
        // Finish a failed job and preserve its diagnostic.
        var id = add("notes.xlsx");
        var errors = List.of(new RowError(2, "Invalid color"));
        store.finish(id, Status.FAILED, 0, errors, NOW.plusSeconds(60));
        assertEquals(errors, store.find(account.getId(), id).orElseThrow().errors());
        assertTrue(store.lockPending(id).isEmpty());
    }
}
