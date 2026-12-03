package com.example.demo.client;

import com.example.demo.exception.CatalogCircuitOpenException;
import com.example.demo.port.DiscountLookup;
import com.example.demo.port.PriceLookup;
import com.example.demo.port.StockLookup;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;

public class ResilientCatalogDecorator implements PriceLookup, StockLookup, DiscountLookup {

    private final PriceLookup priceDelegate;
    private final StockLookup stockDelegate;
    private final DiscountLookup discountDelegate;

    public ResilientCatalogDecorator(Object rawAdapter) {
        this.priceDelegate = (PriceLookup) rawAdapter;
        this.stockDelegate = (StockLookup) rawAdapter;
        this.discountDelegate = (DiscountLookup) rawAdapter;
    }

    @Override
    @CircuitBreaker(name = "catalogService", fallbackMethod = "priceFallback")
    @Retry(name = "catalogService")
    public double getPrice(String sku) {
        return priceDelegate.getPrice(sku);
    }

    @Override
    @CircuitBreaker(name = "catalogService", fallbackMethod = "stockFallback")
    @Retry(name = "catalogService")
    public int getStock(String sku) {
        return stockDelegate.getStock(sku);
    }

    @Override
    @CircuitBreaker(name = "catalogService", fallbackMethod = "discountFallback")
    @Retry(name = "catalogService")
    public int getUserDiscount(String username) {
        return discountDelegate.getUserDiscount(username);
    }

    private double priceFallback(String sku, CallNotPermittedException ex) {
        throw new CatalogCircuitOpenException("Circuit breaker is OPEN for catalogService while fetching price for " + sku);
    }

    private int stockFallback(String sku, CallNotPermittedException ex) {
        throw new CatalogCircuitOpenException("Circuit breaker is OPEN for catalogService while fetching stock for " + sku);
    }

    private int discountFallback(String username, CallNotPermittedException ex) {
        throw new CatalogCircuitOpenException("Circuit breaker is OPEN for catalogService while fetching discount for " + username);
    }
}