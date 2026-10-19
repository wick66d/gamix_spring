package com.wick66d.gamix_spring.order;

import com.wick66d.gamix_spring.events.PaymentCapturedEvent;
import com.wick66d.gamix_spring.events.PaymentFailedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
class OrderPaymentEventHandler {
    private final OrderService orderService;

    OrderPaymentEventHandler(OrderService orderService) {
        this.orderService = orderService;
    }

    @EventListener
    public void onPaymentCaptured(PaymentCapturedEvent event) {
        this.orderService.markPaymentCaptured(event.orderId(), event.capturedAt());
    }

    @EventListener
    public void onPaymentFailed(PaymentFailedEvent event) {
        this.orderService.markPaymentFailed(event.orderId());
    }
}
