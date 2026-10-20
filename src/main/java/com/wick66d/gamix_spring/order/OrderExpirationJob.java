package com.wick66d.gamix_spring.order;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Slf4j
@Component
@AllArgsConstructor
public class OrderExpirationJob {

    private final OrderService orderService;

    @Scheduled(fixedDelayString = "${gamix.orders.expiration-scan-ms:30000}")
    public void expirePendingOrders() {
        for (UUID id : orderService.findExpiredOrders()) {
            try {
                orderService.expire(id);
            } catch (RuntimeException ex) {
                log.error("Failed to expire order {}", id, ex);
            }
        }
    }
}
