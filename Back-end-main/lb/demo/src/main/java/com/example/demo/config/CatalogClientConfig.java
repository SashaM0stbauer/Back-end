package com.example.demo.config;

import com.example.demo.client.grpc.GrpcCatalogAdapter;
import com.example.demo.client.http.CatalogHttpApi;
import com.example.demo.client.http.HttpCatalogAdapter;
import com.example.demo.port.DiscountLookup;
import com.example.demo.port.PriceLookup;
import com.example.demo.port.StockLookup;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

@Configuration
public class CatalogClientConfig {

    private Object createAdapter(
            String mode,
            String baseUrl,
            int connectTimeoutMs,
            int readTimeoutMs,
            String grpcHost,
            int grpcPort,
            long deadlineMs) {

        if ("http".equalsIgnoreCase(mode)) {
            SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
            factory.setConnectTimeout(connectTimeoutMs);
            factory.setReadTimeout(readTimeoutMs);

            RestClient restClient = RestClient.builder()
                    .baseUrl(baseUrl)
                    .requestFactory(factory)
                    .build();

            HttpServiceProxyFactory proxyFactory = HttpServiceProxyFactory
                    .builderFor(RestClientAdapter.create(restClient))
                    .build();

            return new HttpCatalogAdapter(proxyFactory.createClient(CatalogHttpApi.class));
        }

        if ("grpc".equalsIgnoreCase(mode)) {
            ManagedChannel channel = ManagedChannelBuilder
                    .forAddress(grpcHost, grpcPort)
                    .usePlaintext()
                    .build();

            return new GrpcCatalogAdapter(channel, deadlineMs);
        }

        throw new IllegalStateException("Unsupported catalog.client.mode: '" + mode + "'. Allowed values: http, grpc");
    }

    @Bean
    public PriceLookup priceLookup(
            @Value("${catalog.client.mode}") String mode,
            @Value("${catalog.http.base-url}") String baseUrl,
            @Value("${catalog.http.connect-timeout-ms}") int connectTimeoutMs,
            @Value("${catalog.http.read-timeout-ms}") int readTimeoutMs,
            @Value("${catalog.grpc.host}") String grpcHost,
            @Value("${catalog.grpc.port}") int grpcPort,
            @Value("${catalog.grpc.deadline-ms}") long deadlineMs) {
        return (PriceLookup) createAdapter(mode, baseUrl, connectTimeoutMs, readTimeoutMs, grpcHost, grpcPort, deadlineMs);
    }

    @Bean
    public StockLookup stockLookup(PriceLookup priceLookup) {
        return (StockLookup) priceLookup;
    }

    @Bean
    public DiscountLookup discountLookup(PriceLookup priceLookup) {
        return (DiscountLookup) priceLookup;
    }
}