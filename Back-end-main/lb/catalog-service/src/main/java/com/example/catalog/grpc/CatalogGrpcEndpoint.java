package com.example.catalog.grpc;

import com.example.catalog.service.CatalogDataService;
import com.example.contracts.grpc.CatalogServiceGrpc;
import com.example.contracts.grpc.DiscountResponse;
import com.example.contracts.grpc.ItemRequest;
import com.example.contracts.grpc.PriceResponse;
import com.example.contracts.grpc.StockResponse;
import com.example.contracts.grpc.UserRequest;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import org.springframework.stereotype.Component;

@Component
public class CatalogGrpcEndpoint extends CatalogServiceGrpc.CatalogServiceImplBase {

    private final CatalogDataService dataService;

    public CatalogGrpcEndpoint(CatalogDataService dataService) {
        this.dataService = dataService;
    }

    @Override
    public void getPrice(ItemRequest request, StreamObserver<PriceResponse> responseObserver) {
        dataService.findPrice(request.getSku()).ifPresentOrElse(
                price -> {
                    responseObserver.onNext(PriceResponse.newBuilder()
                            .setSku(request.getSku())
                            .setPrice(price)
                            .build());
                    responseObserver.onCompleted();
                },
                () -> responseObserver.onError(Status.NOT_FOUND
                        .withDescription("Price not found for sku: " + request.getSku())
                        .asRuntimeException())
        );
    }

    @Override
    public void getStock(ItemRequest request, StreamObserver<StockResponse> responseObserver) {
        dataService.findStock(request.getSku()).ifPresentOrElse(
                qty -> {
                    responseObserver.onNext(StockResponse.newBuilder()
                            .setSku(request.getSku())
                            .setQuantity(qty)
                            .build());
                    responseObserver.onCompleted();
                },
                () -> responseObserver.onError(Status.NOT_FOUND
                        .withDescription("Stock not found for sku: " + request.getSku())
                        .asRuntimeException())
        );
    }

    @Override
    public void getUserDiscount(UserRequest request, StreamObserver<DiscountResponse> responseObserver) {
        dataService.findDiscount(request.getUsername()).ifPresentOrElse(
                discount -> {
                    responseObserver.onNext(DiscountResponse.newBuilder()
                            .setUsername(request.getUsername())
                            .setDiscountPercent(discount)
                            .build());
                    responseObserver.onCompleted();
                },
                () -> responseObserver.onError(Status.NOT_FOUND
                        .withDescription("Discount not found for user: " + request.getUsername())
                        .asRuntimeException())
        );
    }
}