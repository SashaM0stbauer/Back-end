package com.example.demo.client.http;

import com.example.demo.exception.CatalogItemNotFoundException;
import com.example.demo.exception.CatalogServiceUnavailableException;
import com.example.demo.port.DiscountLookup;
import com.example.demo.port.PriceLookup;
import com.example.demo.port.StockLookup;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;

import java.util.Map;

public class HttpCatalogAdapter implements PriceLookup, StockLookup, DiscountLookup {

    private final CatalogHttpApi api;

    public HttpCatalogAdapter(CatalogHttpApi api) {
        this.api = api;
    }

    @Override
    public double getPrice(String sku) {
        try {
            Map<String, Object> body = api.fetchPrice(sku);
            return ((Number) body.get("price")).doubleValue();
        } catch (HttpClientErrorException.NotFound e) {
            throw new CatalogItemNotFoundException("Price not found for sku: " + sku);
        } catch (RestClientException e) {
            throw new CatalogServiceUnavailableException("Catalog HTTP service is unavailable", e);
        }
    }

    @Override
    public int getStock(String sku) {
        try {
            Map<String, Object> body = api.fetchStock(sku);
            return ((Number) body.get("quantity")).intValue();
        } catch (HttpClientErrorException.NotFound e) {
            throw new CatalogItemNotFoundException("Stock not found for sku: " + sku);
        } catch (RestClientException e) {
            throw new CatalogServiceUnavailableException("Catalog HTTP service is unavailable", e);
        }
    }

    @Override
    public int getUserDiscount(String username) {
        try {
            Map<String, Object> body = api.fetchDiscount(username);
            return ((Number) body.get("discountPercent")).intValue();
        } catch (HttpClientErrorException.NotFound e) {
            throw new CatalogItemNotFoundException("Discount not found for user: " + username);
        } catch (RestClientException e) {
            throw new CatalogServiceUnavailableException("Catalog HTTP service is unavailable", e);
        }
    }
}