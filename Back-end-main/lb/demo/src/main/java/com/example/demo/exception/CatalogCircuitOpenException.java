package com.example.demo.exception;

public class CatalogCircuitOpenException extends RuntimeException {
    public CatalogCircuitOpenException(String message) {
        super(message);
    }
}