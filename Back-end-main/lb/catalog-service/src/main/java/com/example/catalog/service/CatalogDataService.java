package com.example.catalog.service;

import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Optional;

@Service
public class CatalogDataService {

    private final Map<String, Double> prices = Map.of(
            "SKU-100", 1250.0,
            "SKU-200", 499.5,
            "SKU-300", 85.0
    );

    private final Map<String, Integer> stocks = Map.of(
            "SKU-100", 15,
            "SKU-200", 0,
            "SKU-300", 42
    );

    private final Map<String, Integer> discounts = Map.of(
            "admin", 20,
            "alex", 10,
            "guest", 0
    );

    public Optional<Double> findPrice(String sku) {
        return Optional.ofNullable(prices.get(sku));
    }

    public Optional<Integer> findStock(String sku) {
        return Optional.ofNullable(stocks.get(sku));
    }

    public Optional<Integer> findDiscount(String username) {
        return Optional.ofNullable(discounts.get(username));
    }
}