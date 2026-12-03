package com.example.demo.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class CatalogExceptionHandler {

    @ExceptionHandler(CatalogItemNotFoundException.class)
    public ResponseEntity<?> handleNotFound(CatalogItemNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of(
                        "error", "Not Found",
                        "message", ex.getMessage()
                ));
    }

    @ExceptionHandler(CatalogCircuitOpenException.class)
    public ResponseEntity<?> handleCircuitOpen(CatalogCircuitOpenException ex) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of(
                        "error", "Service Unavailable (Circuit Breaker Open)",
                        "message", ex.getMessage()
                ));
    }

    @ExceptionHandler(CatalogServiceUnavailableException.class)
    public ResponseEntity<?> handleUnavailable(CatalogServiceUnavailableException ex) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of(
                        "error", "Service Unavailable",
                        "message", ex.getMessage()
                ));
    }
}