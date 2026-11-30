/*
 * Processes queued spreadsheet imports and records progress and outcomes.
 */
package com.bridgelabz.fundoonotes.service;

import com.bridgelabz.fundoonotes.repository.NoteImportRepository;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class NoteImportWorker {
    private static final Logger LOG = LoggerFactory.getLogger(NoteImportWorker.class);
    private final NoteImportRepository repository;
    private final NoteImportService imports;
    private final JobLauncher launcher;
    private final Job noteImportJob;
    private final boolean workerEnabled;

    public NoteImportWorker(NoteImportRepository repository, NoteImportService imports, JobLauncher launcher,
                            Job noteImportJob, @Value("${fundoo.imports.worker-enabled:true}") boolean workerEnabled) {
        // Store the values needed by the note import worker.
        this.repository = repository;
        this.imports = imports;
        this.launcher = launcher;
        this.noteImportJob = noteImportJob;
        this.workerEnabled = workerEnabled;
    }

    @Scheduled(fixedDelayString = "${fundoo.imports.poll-interval:PT3S}")
    public void poll() {
        if (workerEnabled) {
            processPending();
        }
    }

    public void processPending() {
        // Resolve the pending job IDs before handing each job to the import process.
        for (long id : repository.pendingIds()) {
            try {
                var parameters = new JobParametersBuilder().addLong("importId", id)
                        .addString("launchId", UUID.randomUUID().toString()).toJobParameters();
                if (launcher.run(noteImportJob, parameters).getStatus() == BatchStatus.FAILED) {
                    imports.markUnexpectedFailure(id);
                }
            } catch (Exception failure) {
                LOG.warn("Could not launch import {}. The job will retry.", id, failure);
            }
        }
    }
}
