package com.wick66d.gamix_spring.payment;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Slf4j
@Component
@AllArgsConstructor
public class PaymentExpirationJob {

    private final PaymentService paymentService;

    @Scheduled(fixedDelayString = "${gamix.payment.expiration-scan-ms:30000}")
    public void expireProcessingPayments() {
        for (UUID id : paymentService.findExpiredProcessingPayments()) {
            try {
                paymentService.expire(id);
            } catch (RuntimeException ex) {
                log.error("Failed to expire payment {}", id, ex);
            }
        }
    }
}