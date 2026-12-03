package com.example.demo.batch;

public class InvalidCatalogRowException extends RuntimeException {
    public InvalidCatalogRowException(String message) {
        super(message);
    }
}