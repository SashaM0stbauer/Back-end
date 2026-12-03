package com.example.demo.config;

import com.example.demo.batch.CatalogCsvRow;
import com.example.demo.batch.CatalogImportListeners;
import com.example.demo.batch.CatalogImportProcessor;
import com.example.demo.batch.InvalidCatalogRowException;
import com.example.demo.entity.Product;
import jakarta.persistence.EntityManagerFactory;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobExecutionListener;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.StepListener;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.batch.core.launch.support.TaskExecutorJobLauncher;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.SimpleStepBuilder;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.database.JpaItemWriter;
import org.springframework.batch.item.database.builder.JpaItemWriterBuilder;
import org.springframework.batch.item.file.FlatFileItemReader;
import org.springframework.batch.item.file.FlatFileParseException;
import org.springframework.batch.item.file.builder.FlatFileItemReaderBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.task.SimpleAsyncTaskExecutor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
public class CatalogBatchConfig {

    @Bean(name = "asyncJobLauncher")
    public JobLauncher asyncJobLauncher(JobRepository jobRepository) throws Exception {
        TaskExecutorJobLauncher launcher = new TaskExecutorJobLauncher();
        launcher.setJobRepository(jobRepository);
        SimpleAsyncTaskExecutor executor = new SimpleAsyncTaskExecutor("batch-import-");
        launcher.setTaskExecutor(executor);
        launcher.afterPropertiesSet();
        return launcher;
    }

    @Bean
    @StepScope
    public FlatFileItemReader<CatalogCsvRow> catalogCsvReader(
            @Value("#{jobParameters['file']}") String filePath) {
        FlatFileItemReaderBuilder<CatalogCsvRow> builder = new FlatFileItemReaderBuilder<>();
        return builder
                .name("catalogCsvReader")
                .resource(new FileSystemResource(filePath))
                .linesToSkip(1)
                .delimited()
                .names("sku", "name", "price", "quantity")
                .targetType(CatalogCsvRow.class)
                .build();
    }

    @Bean
    public JpaItemWriter<Product> catalogJpaWriter(EntityManagerFactory entityManagerFactory) {
        JpaItemWriterBuilder<Product> builder = new JpaItemWriterBuilder<>();
        return builder
                .entityManagerFactory(entityManagerFactory)
                .build();
    }

    @Bean
    public Step catalogImportStep(
            JobRepository jobRepository,
            PlatformTransactionManager transactionManager,
            FlatFileItemReader<CatalogCsvRow> catalogCsvReader,
            CatalogImportProcessor processor,
            JpaItemWriter<Product> catalogJpaWriter,
            CatalogImportListeners listeners,
            @Value("${batch.catalog-import.chunk-size:10}") int chunkSize,
            @Value("${batch.catalog-import.skip-limit:5}") int skipLimit) {

        StepBuilder stepBuilder = new StepBuilder("catalogImportStep", jobRepository);
        SimpleStepBuilder<CatalogCsvRow, Product> simpleStep = stepBuilder.chunk(chunkSize, transactionManager);

        return simpleStep
                .reader(catalogCsvReader)
                .processor(processor)
                .writer(catalogJpaWriter)
                .faultTolerant()
                .skipLimit(skipLimit)
                .skip(FlatFileParseException.class)
                .skip(InvalidCatalogRowException.class)
                .skip(DataIntegrityViolationException.class)
                .listener((StepListener) listeners)
                .build();
    }

    @Bean
    public Job catalogImportJob(
            JobRepository jobRepository,
            Step catalogImportStep,
            CatalogImportListeners listeners) {
        return new JobBuilder("catalogImport", jobRepository)
                .listener((JobExecutionListener) listeners)
                .start(catalogImportStep)
                .build();
    }
}