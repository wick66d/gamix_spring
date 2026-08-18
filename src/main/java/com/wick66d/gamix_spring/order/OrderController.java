package com.wick66d.gamix_spring.order;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/orders")
public class OrderController {
    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping("/{orderId}")
    public ResponseEntity<OrderResponse> getBuyerOrder(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID orderId){
        UUID buyerId = UUID.fromString(jwt.getSubject());

        return ResponseEntity.ok(orderService.getBuyerOrder(buyerId, orderId));
    }

    @PreAuthorize("hasAuthority('ROLE_SELLER')")
    @GetMapping("/{orderId}/seller")
    public OrderResponse getSellerOrder(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID orderId){
        UUID sellerId = UUID.fromString(jwt.getSubject());

        return orderService.getSellerOrder(sellerId, orderId);
    }

    @GetMapping("/my-purchases")
    public Page<OrderResponse> myPurchases(@AuthenticationPrincipal Jwt jwt, Pageable pageable){
        UUID buyerId = UUID.fromString(jwt.getSubject());

        return this.orderService.getMyPurchases(buyerId, pageable);
    }

    @GetMapping("/my-sales")
    public Page<OrderResponse> mySales(@AuthenticationPrincipal Jwt jwt, Pageable pageable) {
        UUID sellerId = UUID.fromString(jwt.getSubject());

        return this.orderService.getMySales(sellerId, pageable);
    }

    @GetMapping("/awaiting-seller-sales")
    public Page<OrderResponse> awaitingSellerSales(@AuthenticationPrincipal Jwt jwt, Pageable pageable) {
        UUID sellerId = UUID.fromString(jwt.getSubject());

        return this.orderService.getAwaitingSellerFulfillmentSales(sellerId, pageable);
    }

    @PostMapping("/buy-now")
    public ResponseEntity<OrderResponse> buyNow(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody BuyNowRequest request){
        UUID buyerId = UUID.fromString(jwt.getSubject());

        return ResponseEntity.ok(orderService.buyNow(buyerId, request.listingId(), request.quantity()));
    }

    @PostMapping("/{orderId}/fulfillment/start")
    public ResponseEntity<?> startFulfillment(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID orderId){
        UUID sellerId = UUID.fromString(jwt.getSubject());
        orderService.startFulfillment(orderId, sellerId);
        return ResponseEntity.ok("Starting fulfillment");
    }

    @PostMapping("/{orderId}/fulfillment/deliver")
    public ResponseEntity<Void> deliverOrder(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID orderId){
        UUID sellerId = UUID.fromString(jwt.getSubject());
        orderService.deliverOrder(orderId, sellerId, Instant.now());
        return ResponseEntity.noContent().build();
    }
    @PostMapping("/{orderId}/delivery/confirm")
    public ResponseEntity<Void> confirmDelivery(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID orderId){
        UUID buyerId = UUID.fromString(jwt.getSubject());
        orderService.confirmDelivery(orderId, buyerId, Instant.now());
        return ResponseEntity.noContent().build();
    }

}
