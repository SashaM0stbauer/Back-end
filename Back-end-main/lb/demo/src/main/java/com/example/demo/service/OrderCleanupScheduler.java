package com.example.demo.service;

import com.example.demo.repository.ShopOrderRepository;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class OrderCleanupScheduler {

    private static final Logger log = LoggerFactory.getLogger(OrderCleanupScheduler.class);

    private final ShopOrderRepository orderRepository;

    @Value("${server.port:8081}")
    private String serverPort;

    public OrderCleanupScheduler(ShopOrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @Scheduled(fixedRate = 10000)
    @SchedulerLock(
            name = "orderStatsAuditTask",
            lockAtLeastFor = "8s",
            lockAtMostFor = "25s"
    )
    public void auditOrders() {
        long count = orderRepository.count();
        log.info("[SHEDLOCK-TASK] Instance on port {} acquired lock and executed audit. Total orders in DB: {}",
                serverPort, count);
    }
}