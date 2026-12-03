package com.example.catalog.controller;

import com.example.catalog.service.CatalogDataService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/catalog")
public class CatalogRestController {

    private final CatalogDataService dataService;

    public CatalogRestController(CatalogDataService dataService) {
        this.dataService = dataService;
    }

    @GetMapping("/price/{sku}")
    public ResponseEntity<?> getPrice(@PathVariable String sku) {
        Optional<Double> price = dataService.findPrice(sku);
        if (price.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(Map.of("sku", sku, "price", price.get()));
    }

    @GetMapping("/stock/{sku}")
    public ResponseEntity<?> getStock(@PathVariable String sku) {
        Optional<Integer> qty = dataService.findStock(sku);
        if (qty.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(Map.of("sku", sku, "quantity", qty.get()));
    }

    @GetMapping("/discount/{username}")
    public ResponseEntity<?> getDiscount(@PathVariable String username) {
        Optional<Integer> discount = dataService.findDiscount(username);
        if (discount.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(Map.of("username", username, "discountPercent", discount.get()));
    }
}