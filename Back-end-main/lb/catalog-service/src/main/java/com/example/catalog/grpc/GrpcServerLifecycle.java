package com.example.catalog.grpc;

import io.grpc.Server;
import io.grpc.ServerBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
@ConditionalOnProperty(name = "grpc.server.enabled", havingValue = "true")
public class GrpcServerLifecycle implements SmartLifecycle {

    private static final Logger log = LoggerFactory.getLogger(GrpcServerLifecycle.class);

    private final CatalogGrpcEndpoint endpoint;
    private final int port;
    private Server server;
    private boolean running = false;

    public GrpcServerLifecycle(CatalogGrpcEndpoint endpoint, @Value("${grpc.server.port:9090}") int port) {
        this.endpoint = endpoint;
        this.port = port;
    }

    @Override
    public void start() {
        try {
            server = ServerBuilder.forPort(port)
                    .addService(endpoint)
                    .build()
                    .start();
            running = true;
            log.info("gRPC server started on port {}", port);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to start gRPC server on port " + port, e);
        }
    }

    @Override
    public void stop() {
        if (server != null) {
            server.shutdown();
            running = false;
            log.info("gRPC server stopped");
        }
    }

    @Override
    public boolean isRunning() {
        return running;
    }
}