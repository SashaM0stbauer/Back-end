package com.example.demo.controller;

import org.springframework.batch.core.*;
import org.springframework.batch.core.explore.JobExplorer;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.batch.core.repository.JobExecutionAlreadyRunningException;
import org.springframework.batch.core.repository.JobInstanceAlreadyCompleteException;
import org.springframework.batch.core.repository.JobRestartException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.Principal;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/import/catalog")
public class CatalogImportController {

    private final JobLauncher asyncJobLauncher;
    private final Job catalogImportJob;
    private final JobExplorer jobExplorer;
    private final Path baseImportDir;

    public CatalogImportController(
            @Qualifier("asyncJobLauncher") JobLauncher asyncJobLauncher,
            Job catalogImportJob,
            JobExplorer jobExplorer,
            @Value("${batch.catalog-import.base-dir:./imports}") String baseDir) {
        this.asyncJobLauncher = asyncJobLauncher;
        this.catalogImportJob = catalogImportJob;
        this.jobExplorer = jobExplorer;
        this.baseImportDir = Paths.get(baseDir).toAbsolutePath().normalize();
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> startImport(
            @RequestParam("file") String fileName,
            @RequestParam(value = "rerun", defaultValue = "false") boolean rerun,
            Principal principal) {

        if (fileName == null || fileName.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Parameter 'file' is required"));
        }

        Path resolvedPath = baseImportDir.resolve(fileName).normalize();
        if (!resolvedPath.startsWith(baseImportDir) || resolvedPath.equals(baseImportDir)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of(
                            "error", "Invalid file path (Path Traversal detected)",
                            "file", fileName
                    ));
        }

        if (!Files.exists(resolvedPath) || !Files.isRegularFile(resolvedPath)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of(
                            "error", "CSV file not found in imports directory",
                            "file", fileName
                    ));
        }

        String requestedBy = (principal != null) ? principal.getName() : "admin";

        JobParametersBuilder paramsBuilder = new JobParametersBuilder()
                .addString("file", resolvedPath.toString(), true)
                .addString("requestedBy", requestedBy, false);

        if (rerun) {
            paramsBuilder.addLong("run.id", System.currentTimeMillis(), true);
        }

        try {
            JobExecution execution = asyncJobLauncher.run(catalogImportJob, paramsBuilder.toJobParameters());
            return ResponseEntity.status(HttpStatus.ACCEPTED)
                    .body(Map.of(
                            "executionId", execution.getId(),
                            "status", execution.getStatus().name(),
                            "file", fileName,
                            "rerun", rerun
                    ));
        } catch (JobInstanceAlreadyCompleteException | JobExecutionAlreadyRunningException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of(
                            "error", "Conflict: this file has already been imported or is currently running. Use rerun=true to force re-import.",
                            "file", fileName
                    ));
        } catch (JobRestartException | JobParametersInvalidException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/{executionId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> getImportStatus(@PathVariable Long executionId) {
        JobExecution execution = jobExplorer.getJobExecution(executionId);
        if (execution == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "JobExecution not found", "executionId", executionId));
        }

        long readCount = 0;
        long writeCount = 0;
        long filterCount = 0;
        long skipCount = 0;

        for (StepExecution step : execution.getStepExecutions()) {
            readCount += step.getReadCount();
            writeCount += step.getWriteCount();
            filterCount += step.getFilterCount();
            skipCount += step.getSkipCount();
        }

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("executionId", execution.getId());
        response.put("jobName", execution.getJobInstance().getJobName());
        response.put("status", execution.getStatus().name());
        response.put("exitCode", execution.getExitStatus().getExitCode());
        response.put("startTime", execution.getStartTime());
        response.put("endTime", execution.getEndTime());
        response.put("read", readCount);
        response.put("write", writeCount);
        response.put("filter", filterCount);
        response.put("skip", skipCount);

        return ResponseEntity.ok(response);
    }
}