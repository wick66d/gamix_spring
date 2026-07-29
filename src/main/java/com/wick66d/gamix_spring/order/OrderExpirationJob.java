package com.wick66d.gamix_spring.order;

import lombok.AllArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
@AllArgsConstructor
public class OrderExpirationJob {

    private final OrderService orderService;

    @Scheduled(fixedDelayString = "${gamix.orders.expiration-scan-ms:30000}")
    public void expirePendingOrders(){
        Instant now = Instant.now();
        orderService.findExpiredOrders(now).forEach(uuid -> orderService.expire(now, uuid));
    }
}
