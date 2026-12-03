package com.example.demo.client.grpc;

import com.example.contracts.grpc.CatalogServiceGrpc;
import com.example.contracts.grpc.ItemRequest;
import com.example.contracts.grpc.UserRequest;
import com.example.demo.exception.CatalogItemNotFoundException;
import com.example.demo.exception.CatalogServiceUnavailableException;
import com.example.demo.port.DiscountLookup;
import com.example.demo.port.PriceLookup;
import com.example.demo.port.StockLookup;
import io.grpc.ManagedChannel;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import jakarta.annotation.PreDestroy;

import java.util.concurrent.TimeUnit;

public class GrpcCatalogAdapter implements PriceLookup, StockLookup, DiscountLookup {

    private final ManagedChannel channel;
    private final CatalogServiceGrpc.CatalogServiceBlockingStub stub;
    private final long deadlineMs;

    public GrpcCatalogAdapter(ManagedChannel channel, long deadlineMs) {
        this.channel = channel;
        this.stub = CatalogServiceGrpc.newBlockingStub(channel);
        this.deadlineMs = deadlineMs;
    }

    @Override
    public double getPrice(String sku) {
        try {
            return stub.withDeadlineAfter(deadlineMs, TimeUnit.MILLISECONDS)
                    .getPrice(ItemRequest.newBuilder().setSku(sku).build())
                    .getPrice();
        } catch (StatusRuntimeException e) {
            throw mapException(e, "Price not found for sku: " + sku);
        }
    }

    @Override
    public int getStock(String sku) {
        try {
            return stub.withDeadlineAfter(deadlineMs, TimeUnit.MILLISECONDS)
                    .getStock(ItemRequest.newBuilder().setSku(sku).build())
                    .getQuantity();
        } catch (StatusRuntimeException e) {
            throw mapException(e, "Stock not found for sku: " + sku);
        }
    }

    @Override
    public int getUserDiscount(String username) {
        try {
            return stub.withDeadlineAfter(deadlineMs, TimeUnit.MILLISECONDS)
                    .getUserDiscount(UserRequest.newBuilder().setUsername(username).build())
                    .getDiscountPercent();
        } catch (StatusRuntimeException e) {
            throw mapException(e, "Discount not found for user: " + username);
        }
    }

    private RuntimeException mapException(StatusRuntimeException e, String notFoundMessage) {
        if (e.getStatus().getCode() == Status.Code.NOT_FOUND) {
            return new CatalogItemNotFoundException(notFoundMessage);
        }
        return new CatalogServiceUnavailableException("Catalog gRPC service is unavailable: " + e.getStatus().getCode(), e);
    }

    @PreDestroy
    public void shutdown() {
        channel.shutdown();
    }
}