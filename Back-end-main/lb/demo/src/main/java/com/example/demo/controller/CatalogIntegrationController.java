package com.example.demo.controller;

import com.example.demo.port.DiscountLookup;
import com.example.demo.port.PriceLookup;
import com.example.demo.port.StockLookup;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/integration")
public class CatalogIntegrationController {

    private final PriceLookup priceLookup;
    private final StockLookup stockLookup;
    private final DiscountLookup discountLookup;
    private final String mode;

    public CatalogIntegrationController(
            PriceLookup priceLookup,
            StockLookup stockLookup,
            DiscountLookup discountLookup,
            @Value("${catalog.client.mode}") String mode) {
        this.priceLookup = priceLookup;
        this.stockLookup = stockLookup;
        this.discountLookup = discountLookup;
        this.mode = mode;
    }

    @GetMapping("/quote/{sku}")
    public ResponseEntity<?> getQuote(
            @PathVariable String sku,
            @RequestParam(defaultValue = "guest") String user) {
        double basePrice = priceLookup.getPrice(sku);
        int stock = stockLookup.getStock(sku);
        int discountPercent = discountLookup.getUserDiscount(user);
        double finalPrice = basePrice * (100 - discountPercent) / 100.0;

        return ResponseEntity.ok(Map.of(
                "transport", mode,
                "sku", sku,
                "basePrice", basePrice,
                "stock", stock,
                "user", user,
                "discountPercent", discountPercent,
                "finalPrice", finalPrice
        ));
    }
}