package com.example.demo.controller;

import com.example.demo.audit.AuditRevision;
import com.example.demo.entity.Product;
import jakarta.persistence.EntityManager;
import org.hibernate.envers.AuditReader;
import org.hibernate.envers.AuditReaderFactory;
import org.hibernate.envers.RevisionType;
import org.hibernate.envers.query.AuditEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/admin/products")
public class ProductHistoryController {

    private final EntityManager entityManager;

    public ProductHistoryController(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    public record ProductRevisionDto(
            Integer revision,
            String revisionType,
            Instant changedAt,
            String changedBy,
            Long id,
            String sku,
            String name,
            BigDecimal price
    ) {}

    @GetMapping("/{id}/history")
    @PreAuthorize("hasRole('ADMIN')")
    public List<ProductRevisionDto> getProductHistory(@PathVariable Long id) {
        AuditReader reader = AuditReaderFactory.get(entityManager);
        List<?> rows = reader.createQuery()
                .forRevisionsOfEntity(Product.class, false, true)
                .add(AuditEntity.id().eq(id))
                .addOrder(AuditEntity.revisionNumber().asc())
                .getResultList();

        List<ProductRevisionDto> result = new ArrayList<>();
        for (Object rowObj : rows) {
            Object[] tuple = (Object[]) rowObj;
            Product snapshot = (Product) tuple[0];
            AuditRevision rev = (AuditRevision) tuple[1];
            RevisionType revType = (RevisionType) tuple[2];

            result.add(new ProductRevisionDto(
                    rev.getId(),
                    revType.name(),
                    Instant.ofEpochMilli(rev.getTimestamp()),
                    rev.getChangedBy(),
                    snapshot.getId(),
                    snapshot.getSku(),
                    snapshot.getName(),
                    snapshot.getPrice()
            ));
        }
        return result;
    }
}