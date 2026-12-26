package com.wick66d.gamix_spring.payment;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/refunds")
class RefundController {
    private final RefundService refundService;

    RefundController(RefundService refundService) {
        this.refundService = refundService;
    }

    @GetMapping("/orders/{orderId}")
    public ResponseEntity<List<RefundResponse>> getOrderRefunds(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID orderId) {
        UUID buyerId = UUID.fromString(jwt.getSubject());

        return ResponseEntity.ok(refundService.getOrderRefunds(orderId, buyerId));
    }
}
