package com.example.demo.batch;

import com.example.demo.entity.Product;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobExecutionListener;
import org.springframework.batch.core.SkipListener;
import org.springframework.batch.item.file.FlatFileParseException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CatalogImportListeners implements JobExecutionListener, SkipListener<CatalogCsvRow, Product> {

    private static final Logger log = LoggerFactory.getLogger(CatalogImportListeners.class);

    @Override
    public void beforeJob(JobExecution jobExecution) {
        var context = SecurityContextHolder.createEmptyContext();
        var auth = UsernamePasswordAuthenticationToken.authenticated(
                "batch:catalogImport",
                null,
                List.of(new SimpleGrantedAuthority("ROLE_BATCH"))
        );
        context.setAuthentication(auth);
        SecurityContextHolder.setContext(context);
        log.info("[BATCH] Started job executionId={} as identity 'batch:catalogImport'", jobExecution.getId());
    }

    @Override
    public void afterJob(JobExecution jobExecution) {
        log.info("[BATCH] Finished job executionId={} with status={}",
                jobExecution.getId(), jobExecution.getStatus());
        SecurityContextHolder.clearContext();
    }

    @Override
    public void onSkipInRead(Throwable t) {
        if (t instanceof FlatFileParseException parseEx) {
            log.warn("[BATCH-SKIP][READ] Line #{}: {} | raw='{}'",
                    parseEx.getLineNumber(), parseEx.getMessage(), parseEx.getInput());
        } else {
            log.warn("[BATCH-SKIP][READ] Reason: {}", t.getMessage());
        }
    }

    @Override
    public void onSkipInProcess(CatalogCsvRow item, Throwable t) {
        log.warn("[BATCH-SKIP][PROCESS] Item SKU='{}' skipped. Reason: {}",
                item != null ? item.getSku() : "unknown", t.getMessage());
    }

    @Override
    public void onSkipInWrite(Product item, Throwable t) {
        log.warn("[BATCH-SKIP][WRITE] Product SKU='{}' skipped. Reason: {}",
                item != null ? item.getSku() : "unknown", t.getMessage());
    }
}