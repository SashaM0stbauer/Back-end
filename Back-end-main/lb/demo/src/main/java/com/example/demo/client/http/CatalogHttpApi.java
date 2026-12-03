package com.example.demo.client.http;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

import java.util.Map;

@HttpExchange("/api/catalog")
public interface CatalogHttpApi {

    @GetExchange("/price/{sku}")
    Map<String, Object> fetchPrice(@PathVariable String sku);

    @GetExchange("/stock/{sku}")
    Map<String, Object> fetchStock(@PathVariable String sku);

    @GetExchange("/discount/{username}")
    Map<String, Object> fetchDiscount(@PathVariable String username);
}