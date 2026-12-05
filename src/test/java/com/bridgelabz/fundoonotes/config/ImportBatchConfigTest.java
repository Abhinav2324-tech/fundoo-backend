/*
 * Checks construction and identity of the workbook import batch job.
 */
package com.bridgelabz.fundoonotes.config;

import com.bridgelabz.fundoonotes.FundooNotesApplicationTest.TestMailSender;
import com.bridgelabz.fundoonotes.service.*;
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

class ImportBatchConfigTest {

    private final Job job = new ImportBatchConfig().noteImportJob(mock(JobRepository.class),
            mock(org.springframework.transaction.PlatformTransactionManager.class), mock(NoteImportService.class));

    @Test
    void providesTheExpectedJobName() {
        // The worker can select the job by its stable name.
        assertEquals("noteImportJob", job.getName());
    }

    @Test
    void registersTheWorkbookStep() {
        // Check that the job includes the expected step.
        assertEquals(List.of("importWorkbook"), ((org.springframework.batch.core.job.SimpleJob) job).getStepNames().stream().toList());
    }

    @Test
    void resolvesTheWorkbookStep() {
        // Retrieve the configured tasklet step by name.
        assertNotNull(((org.springframework.batch.core.job.SimpleJob) job).getStep("importWorkbook"));
    }

    @Test
    void allowsRestartingInterruptedJobs() {
        // The job supports Spring Batch restart semantics.
        assertTrue(job.isRestartable());
    }

    @Test
    void assignsAParametersValidator() {
        // The job includes the configured default parameter validator.
        assertNotNull(job.getJobParametersValidator());
    }
}
