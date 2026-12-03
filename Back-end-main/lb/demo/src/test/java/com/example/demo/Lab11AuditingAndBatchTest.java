package com.example.demo;

import com.example.demo.audit.CurrentAuditor;
import com.example.demo.batch.CatalogCsvRow;
import com.example.demo.batch.CatalogImportProcessor;
import com.example.demo.batch.InvalidCatalogRowException;
import com.example.demo.controller.CatalogImportController;
import com.example.demo.entity.Product;
import com.example.demo.repository.ProductRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.explore.JobExplorer;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class Lab11AuditingAndBatchTest {

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void currentAuditorThrowsWhenUnauthenticated() {
        SecurityContextHolder.clearContext();
        assertThrows(IllegalStateException.class, CurrentAuditor::require);
    }

    @Test
    void currentAuditorExtractsAuthenticatedUser() {
        var auth = UsernamePasswordAuthenticationToken.authenticated("admin_alex", null, List.of());
        SecurityContextHolder.getContext().setAuthentication(auth);
        assertEquals("admin_alex", CurrentAuditor.require());
    }

    @Test
    void processorCreatesUpdatesAndFiltersUnchangedRows() {
        ProductRepository repo = mock(ProductRepository.class);
        CatalogImportProcessor processor = new CatalogImportProcessor(repo);

        when(repo.findBySku("SKU-1")).thenReturn(Optional.empty());
        CatalogCsvRow row1 = new CatalogCsvRow();
        row1.setSku("SKU-1");
        row1.setName("Mouse");
        row1.setPrice("500.00");
        row1.setQuantity("10");

        Product created = processor.process(row1);
        assertNotNull(created);
        assertEquals("SKU-1", created.getSku());

        Product existing = Product.builder()
                .id(1L).sku("SKU-1").name("Mouse").price(new BigDecimal("500.00")).quantity(10)
                .build();
        when(repo.findBySku("SKU-1")).thenReturn(Optional.of(existing));

        assertNull(processor.process(row1));

        CatalogCsvRow badRow = new CatalogCsvRow();
        badRow.setSku("SKU-BAD");
        badRow.setName("Broken");
        badRow.setPrice("-10");
        badRow.setQuantity("1");
        assertThrows(InvalidCatalogRowException.class, () -> processor.process(badRow));
    }

    @Test
    void controllerRejectsPathTraversal() {
        CatalogImportController controller = new CatalogImportController(
                mock(JobLauncher.class),
                mock(Job.class),
                mock(JobExplorer.class),
                "./imports"
        );

        var response = controller.startImport("../application.yml", false, () -> "admin");
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }
}