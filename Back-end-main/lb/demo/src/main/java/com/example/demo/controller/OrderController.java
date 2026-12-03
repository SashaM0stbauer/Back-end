package com.example.demo.controller;

import com.example.demo.entity.IdempotencyRecord;
import com.example.demo.entity.ShopOrder;
import com.example.demo.port.DiscountLookup;
import com.example.demo.port.PriceLookup;
import com.example.demo.repository.IdempotencyRecordRepository;
import com.example.demo.repository.ShopOrderRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.Principal;
import java.util.Optional;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private static final Logger log = LoggerFactory.getLogger(OrderController.class);

    private final ShopOrderRepository orderRepository;
    private final IdempotencyRecordRepository idempotencyRepository;
    private final PriceLookup priceLookup;
    private final DiscountLookup discountLookup;
    private final ObjectMapper objectMapper;

    public OrderController(
            ShopOrderRepository orderRepository,
            IdempotencyRecordRepository idempotencyRepository,
            PriceLookup priceLookup,
            DiscountLookup discountLookup,
            ObjectMapper objectMapper) {
        this.orderRepository = orderRepository;
        this.idempotencyRepository = idempotencyRepository;
        this.priceLookup = priceLookup;
        this.discountLookup = discountLookup;
        this.objectMapper = objectMapper;
    }

    public record CreateOrderRequest(String sku, int quantity, String user) {}

    @PostMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<String> createOrder(
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @RequestBody CreateOrderRequest request,
            Principal principal) throws Exception {

        String username = (principal != null)
                ? principal.getName()
                : (request.user() != null && !request.user().isBlank() ? request.user() : "anonymous");

        boolean hasKey = idempotencyKey != null && !idempotencyKey.isBlank();

        if (hasKey) {
            Optional<IdempotencyRecord> existing =
                    idempotencyRepository.findByIdempotencyKeyAndUsername(idempotencyKey, username);
            if (existing.isPresent()) {
                IdempotencyRecord cached = existing.get();
                log.info("[IDEMPOTENCY] Returning cached response for key='{}', user='{}'", idempotencyKey, username);
                return ResponseEntity.status(cached.getHttpStatus())
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(cached.getResponseBody());
            }
        }

        BigDecimal unitPrice = BigDecimal.valueOf(priceLookup.getPrice(request.sku()));
        int discountPercent = discountLookup.getUserDiscount(username);

        BigDecimal rawTotal = unitPrice.multiply(BigDecimal.valueOf(request.quantity()));
        BigDecimal multiplier = BigDecimal.valueOf(100 - discountPercent)
                .divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);
        BigDecimal finalTotal = rawTotal.multiply(multiplier).setScale(2, RoundingMode.HALF_UP);

        ShopOrder order = new ShopOrder();
        order.setSku(request.sku());
        order.setQuantity(request.quantity());
        order.setUsername(username);
        order.setTotalPrice(finalTotal);

        ShopOrder savedOrder = orderRepository.save(order);
        String jsonBody = objectMapper.writeValueAsString(savedOrder);
        int statusCode = HttpStatus.CREATED.value();

        if (hasKey) {
            idempotencyRepository.save(new IdempotencyRecord(idempotencyKey, username, statusCode, jsonBody));
            log.info("[IDEMPOTENCY] Saved response for key='{}', user='{}', orderId={}",
                    idempotencyKey, username, savedOrder.getId());
        }

        return ResponseEntity.status(statusCode)
                .contentType(MediaType.APPLICATION_JSON)
                .body(jsonBody);
    }
}