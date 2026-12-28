package com.wick66d.gamix_spring.payment;

import com.wick66d.gamix_spring.order.OrderService;
import com.wick66d.gamix_spring.order.RefundDecision;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

@Slf4j
@Component
@AllArgsConstructor
public class OrderAcceptByExpirationJob {
    private final OrderService orderService;
    private final OrderRefunds orderRefunds;

    @Scheduled(fixedDelayString = "${gamix.orders.accept-by-scan-ms:60000}")
    public void expireAcceptByOrders() {
        for (UUID id : orderService.findExpiredAcceptByOrders()) {
            try {
                UUID key = UUID.nameUUIDFromBytes(("accept-by-refund:" + id).getBytes(StandardCharsets.UTF_8));
                orderRefunds.startRefund(id, key, RefundDecision.sellerDidNotStart());
            } catch (RuntimeException ex) {
                log.error("Failed to refund order {} that the seller did not start", id, ex);
            }
        }
    }
}
