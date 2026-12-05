/*
 * Checks polling configuration, launch inputs, and handling of failed or unavailable jobs.
 */
package com.bridgelabz.fundoonotes.service;

import com.bridgelabz.fundoonotes.FundooNotesApplicationTest.TestMailSender;
import com.bridgelabz.fundoonotes.repository.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.batch.core.*;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class NoteImportWorkerTest {

    private final NoteImportRepository store = mock(NoteImportRepository.class);

    private final NoteImportService imports = mock(NoteImportService.class);

    private final JobLauncher launcher = mock(JobLauncher.class);

    private final Job job = mock(Job.class);

    private NoteImportWorker worker(boolean enabled) {
        // Reuse the same isolated collaborators for either polling mode.
        return new NoteImportWorker(store, imports, launcher, job, enabled);
    }

    private void pending(BatchStatus status) {
        // Represent one database job and control its completion result.
        when(store.pendingIds()).thenReturn(List.of(8L));
        var result = mock(JobExecution.class);
        when(result.getStatus()).thenReturn(status);
        assertDoesNotThrow(() -> when(launcher.run(eq(job), any(JobParameters.class))).thenReturn(result));
    }

    @Test
    void doesNotPollWhenDisabled() {
        // Disabled background processing avoids the pending-job query.
        worker(false).poll();
        verifyNoInteractions(store, launcher);
    }

    @Test
    void launchesNothingWhenNoJobsArePending() {
        // An empty queue does not call the batch launcher.
        worker(true).poll();
        verify(store).pendingIds();
        verifyNoInteractions(launcher);
    }

    @Test
    void launchesABatchWithThePendingIdentifier() {
        // Capture the batch parameters for a concrete pending job.
        pending(BatchStatus.COMPLETED);
        worker(true).poll();
        var parameters = org.mockito.ArgumentCaptor.forClass(JobParameters.class);
        assertDoesNotThrow(() -> verify(launcher).run(eq(job), parameters.capture()));
        assertEquals(8L, parameters.getValue().getLong("importId"));
    }

    @Test
    void marksAFailedJob() {
        // Inform the import service if the batch finishes in a failed state.
        pending(BatchStatus.FAILED);
        worker(true).processPending();
        verify(imports).markUnexpectedFailure(8L);
    }

    @Test
    void doesNotMarkASuccessfulJobAsFailed() {
        // Successful jobs retain the batch result without failure handling.
        pending(BatchStatus.COMPLETED);
        worker(true).processPending();
        verifyNoInteractions(imports);
    }
}
