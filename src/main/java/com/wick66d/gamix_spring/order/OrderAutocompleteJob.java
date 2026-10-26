package com.wick66d.gamix_spring.order;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Slf4j
@Component
@AllArgsConstructor
public class OrderAutocompleteJob {
    private final OrderService orderService;

    @Scheduled(fixedDelayString = "${gamix.orders.auto-complete-scan-ms:60000}")
    public void autoCompleteAutoDeliveryTypes() {
        for (UUID id : orderService.findAutoCompleteOrders()) {
            try {
                orderService.autoComplete(id);
            } catch (RuntimeException ex) {
                log.error("Failed to autocomplete order {}", id, ex);
            }
        }
    }
}
