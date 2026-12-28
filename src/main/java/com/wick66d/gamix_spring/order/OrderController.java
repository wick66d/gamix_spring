package com.wick66d.gamix_spring.order;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/orders")
public class OrderController {
    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping("/{orderId}")
    public ResponseEntity<OrderBuyerResponse> getBuyerOrder(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID orderId) {
        UUID buyerId = UUID.fromString(jwt.getSubject());

        return ResponseEntity.ok(orderService.getBuyerOrder(orderId, buyerId));
    }

    @GetMapping("/{orderId}/seller")
    public ResponseEntity<OrderSellerResponse> getSellerOrder(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID orderId) {
        UUID sellerId = UUID.fromString(jwt.getSubject());

        return ResponseEntity.ok(orderService.getSellerOrder(orderId, sellerId));
    }

    @PostMapping("/{orderId}/delivery")
    public ResponseEntity<DeliveryCodeResponse> revealDelivery(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID orderId) {
        UUID buyerId = UUID.fromString(jwt.getSubject());
        DeliveryCodeResponse response = orderService.revealDelivery(orderId, buyerId);

        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(response);
    }

    @GetMapping("/my-purchases")
    public Page<OrderBuyerResponse> myPurchases(@AuthenticationPrincipal Jwt jwt, Pageable pageable) {
        UUID buyerId = UUID.fromString(jwt.getSubject());

        return this.orderService.getMyPurchases(buyerId, pageable);
    }

    @GetMapping("/my-sales")
    public Page<OrderSellerResponse> mySales(@AuthenticationPrincipal Jwt jwt,
                                             @RequestParam(defaultValue = "COMPLETED") OrderStatus status,
                                             Pageable pageable) {
        UUID sellerId = UUID.fromString(jwt.getSubject());

        return this.orderService.getMySales(sellerId, status, pageable);
    }

    @GetMapping("/awaiting-seller-sales")
    public Page<OrderSellerResponse> awaitingSellerSales(@AuthenticationPrincipal Jwt jwt, Pageable pageable) {
        UUID sellerId = UUID.fromString(jwt.getSubject());

        return this.orderService.getAwaitingSellerFulfillmentSales(sellerId, pageable);
    }

    @PostMapping("/buy-now")
    public ResponseEntity<OrderResponse> buyNow(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody BuyNowRequest request) {
        UUID buyerId = UUID.fromString(jwt.getSubject());

        return ResponseEntity.ok(orderService.buyNow(buyerId, request.listingId(), request.quantity()));
    }

    @PostMapping("/{orderId}/fulfillment/start")
    public ResponseEntity<?> startFulfillment(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID orderId) {
        UUID sellerId = UUID.fromString(jwt.getSubject());
        orderService.startFulfillment(orderId, sellerId);
        return ResponseEntity.ok("Starting fulfillment");
    }

    @PostMapping("/{orderId}/fulfillment/deliver")
    public ResponseEntity<Void> deliverOrder(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID orderId) {
        UUID sellerId = UUID.fromString(jwt.getSubject());
        orderService.deliverOrder(orderId, sellerId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{orderId}/cancel")
    public ResponseEntity<Void> cancelOrder(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID orderId) {
        UUID buyerId = UUID.fromString(jwt.getSubject());
        orderService.cancelOrder(orderId, buyerId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{orderId}/delivery/confirm")
    public ResponseEntity<Void> confirmDelivery(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID orderId) {
        UUID buyerId = UUID.fromString(jwt.getSubject());
        orderService.completeOrder(orderId, buyerId);
        return ResponseEntity.noContent().build();
    }

}
