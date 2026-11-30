/*
 * Configures the Spring Batch job and steps used to process queued note
 * imports.
 */
package com.bridgelabz.fundoonotes.config;

import com.bridgelabz.fundoonotes.service.NoteImportService;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.repeat.RepeatStatus;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration(proxyBeanMethods = false)
public class ImportBatchConfig {
    @Bean
    Job noteImportJob(JobRepository repository, PlatformTransactionManager transactions, NoteImportService imports) {
        // Look up the long used by this operation.
        Step step = new StepBuilder("importWorkbook", repository).tasklet((contribution, context) -> {
            Long id = contribution.getStepExecution().getJobParameters().getLong("importId");
            imports.importNotes(id);
            return RepeatStatus.FINISHED;
        }, transactions).build();
        return new JobBuilder("noteImportJob", repository).start(step).build();
    }
}
