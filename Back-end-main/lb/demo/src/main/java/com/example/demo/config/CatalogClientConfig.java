package com.example.demo.config;

import com.example.demo.client.ResilientCatalogDecorator;
import com.example.demo.client.grpc.GrpcCatalogAdapter;
import com.example.demo.client.http.CatalogHttpApi;
import com.example.demo.client.http.HttpCatalogAdapter;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.retry.RetryRegistry;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

@Configuration
public class CatalogClientConfig {

    private static final Logger log = LoggerFactory.getLogger(CatalogClientConfig.class);

    private final CircuitBreakerRegistry circuitBreakerRegistry;
    private final RetryRegistry retryRegistry;

    public CatalogClientConfig(CircuitBreakerRegistry circuitBreakerRegistry, RetryRegistry retryRegistry) {
        this.circuitBreakerRegistry = circuitBreakerRegistry;
        this.retryRegistry = retryRegistry;
    }

    @PostConstruct
    public void registerResilienceListeners() {
        retryRegistry.retry("catalogService").getEventPublisher()
                .onRetry(event -> log.warn("[RETRY] Attempt #{} for catalogService due to: {}",
                        event.getNumberOfRetryAttempts(),
                        event.getLastThrowable() != null ? event.getLastThrowable().getMessage() : "unknown"));

        circuitBreakerRegistry.circuitBreaker("catalogService").getEventPublisher()
                .onStateTransition(event -> log.warn("[CIRCUIT-BREAKER] State changed: {}",
                        event.getStateTransition()));
    }

    @Bean
    public ResilientCatalogDecorator catalogPort(
            @Value("${catalog.client.mode}") String mode,
            @Value("${catalog.http.base-url}") String baseUrl,
            @Value("${catalog.http.connect-timeout-ms}") int connectTimeoutMs,
            @Value("${catalog.http.read-timeout-ms}") int readTimeoutMs,
            @Value("${catalog.grpc.host}") String grpcHost,
            @Value("${catalog.grpc.port}") int grpcPort,
            @Value("${catalog.grpc.deadline-ms}") long deadlineMs) {

        Object rawAdapter;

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

            rawAdapter = new HttpCatalogAdapter(proxyFactory.createClient(CatalogHttpApi.class));
        } else if ("grpc".equalsIgnoreCase(mode)) {
            ManagedChannel channel = ManagedChannelBuilder
                    .forAddress(grpcHost, grpcPort)
                    .usePlaintext()
                    .build();

            rawAdapter = new GrpcCatalogAdapter(channel, deadlineMs);
        } else {
            throw new IllegalStateException("Unsupported catalog.client.mode: '" + mode + "'. Allowed values: http, grpc");
        }

        return new ResilientCatalogDecorator(rawAdapter);
    }
}