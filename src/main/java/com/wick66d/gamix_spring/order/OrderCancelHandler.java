package com.wick66d.gamix_spring.order;

import com.wick66d.gamix_spring.store.UnpublishReason;
import com.wick66d.gamix_spring.store.events.ListingUnpublishedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class OrderCancelHandler {
    private final OrderRepository orderRepository;
    private final OrderService orderService;

    public OrderCancelHandler(OrderRepository orderRepository, OrderService orderService) {
        this.orderRepository = orderRepository;
        this.orderService = orderService;
    }

    @EventListener
    public void on(ListingUnpublishedEvent event) {
        if (event.reason() != UnpublishReason.SELLER_SUSPENDED) {
            return;
        }

        List<Order> unpaid = orderRepository.findByOrderStatusAndOrderItem_ListingId(OrderStatus.PENDING_PAYMENT, event.listingId());
        for (Order order : unpaid) {
            orderService.cancelOrderBySystemIfPending(order.getId());
        }
    }
}
