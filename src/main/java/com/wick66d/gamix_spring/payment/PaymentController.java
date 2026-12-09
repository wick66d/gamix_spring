package com.wick66d.gamix_spring.payment;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/payments")
class PaymentController {
    private final PaymentService paymentService;

    PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/orders/{orderId}")
    public ResponseEntity<PaymentResponse> startPayment(@AuthenticationPrincipal Jwt jwt,
                                                        @PathVariable UUID orderId, @RequestHeader("Idempotency-Key") UUID idempotencyKey) {
        UUID buyerId = UUID.fromString(jwt.getSubject());

        PaymentResponse paymentResponse = paymentService.startPayment(orderId, buyerId, idempotencyKey);

        return ResponseEntity.ok(paymentResponse);
    }

    @PostMapping("/orders/{orderId}/balance")
    public ResponseEntity<PaymentResponse> startPaymentWithBalance(@AuthenticationPrincipal Jwt jwt,
                                                                   @PathVariable UUID orderId, @RequestHeader("Idempotency-Key") UUID idempotencyKey) {
        UUID buyerId = UUID.fromString(jwt.getSubject());

        PaymentResponse paymentResponse = paymentService.startPaymentWithBalance(orderId, buyerId, idempotencyKey);

        return ResponseEntity.ok(paymentResponse);
    }


}
