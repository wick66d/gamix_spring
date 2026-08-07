package com.wick66d.gamix_spring.order;

import jakarta.validation.Valid;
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

    @PostMapping("/buy-now")
    public ResponseEntity<OrderResponse> buyNow(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody BuyNowRequest request){
        UUID buyerId = UUID.fromString(jwt.getSubject());

        return ResponseEntity.ok(orderService.buyNow(buyerId, request.listingId(), request.quantity()));
    }



    @GetMapping("/my-purchases")
    public ResponseEntity<Order> myPurchases(){
        return ResponseEntity.ok(new Order());
    }

    @GetMapping("/{orderId}")
    public ResponseEntity<Order> getOrder(@PathVariable UUID orderId){
        return ResponseEntity.ok(new Order());
    }

    @GetMapping("/my-sales")
    public ResponseEntity<Order> mySales(){
        return ResponseEntity.ok(new Order());
    }


}
