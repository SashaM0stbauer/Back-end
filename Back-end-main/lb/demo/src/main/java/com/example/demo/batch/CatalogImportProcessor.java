package com.example.demo.batch;

import com.example.demo.entity.Product;
import com.example.demo.repository.ProductRepository;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

@Component
public class CatalogImportProcessor implements ItemProcessor<CatalogCsvRow, Product> {

    private final ProductRepository productRepository;

    public CatalogImportProcessor(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Override
    public Product process(CatalogCsvRow row) {
        if (row.getSku() == null || row.getSku().isBlank()) {
            throw new InvalidCatalogRowException("SKU must not be blank");
        }
        if (row.getName() == null || row.getName().isBlank()) {
            throw new InvalidCatalogRowException("Name must not be blank for SKU=" + row.getSku());
        }

        BigDecimal price;
        int quantity;
        try {
            price = new BigDecimal(row.getPrice().trim());
            quantity = Integer.parseInt(row.getQuantity().trim());
        } catch (Exception e) {
            throw new InvalidCatalogRowException("Invalid number format for SKU=" + row.getSku());
        }

        if (price.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidCatalogRowException("Price must be positive for SKU=" + row.getSku());
        }
        if (quantity < 0) {
            throw new InvalidCatalogRowException("Quantity must be >= 0 for SKU=" + row.getSku());
        }

        String normalizedSku = row.getSku().trim();
        String normalizedName = row.getName().trim();

        Optional<Product> existingOpt = productRepository.findBySku(normalizedSku);
        if (existingOpt.isEmpty()) {
            return Product.builder()
                    .sku(normalizedSku)
                    .name(normalizedName)
                    .price(price)
                    .quantity(quantity)
                    .build();
        }

        Product existing = existingOpt.get();
        boolean unchanged = Objects.equals(existing.getName(), normalizedName)
                && existing.getPrice().compareTo(price) == 0
                && Objects.equals(existing.getQuantity(), quantity);

        if (unchanged) {
            return null;
        }

        existing.setName(normalizedName);
        existing.setPrice(price);
        existing.setQuantity(quantity);
        return existing;
    }
}