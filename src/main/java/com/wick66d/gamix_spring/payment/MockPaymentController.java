package com.wick66d.gamix_spring.payment;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/payments/mock/checkout")
@Profile({"local", "test"})
@ConditionalOnProperty(
        name = "gamix.payment.provider",
        havingValue = "mock"
)
public class MockPaymentController {
    private final PaymentService paymentService;

    MockPaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @GetMapping("/{providerPaymentId}")
    public ResponseEntity<PaymentResponse> checkout(@AuthenticationPrincipal Jwt jwt,
                                                    @PathVariable String providerPaymentId) {
        UUID buyerId = UUID.fromString(jwt.getSubject());

        return ResponseEntity.ok(paymentService.getMockCheckout(providerPaymentId, buyerId));
    }

    @PostMapping("/{providerPaymentId}/succeed")
    public ResponseEntity<PaymentResponse> succeed(@AuthenticationPrincipal Jwt jwt, @PathVariable String providerPaymentId) {
        UUID buyerId = UUID.fromString(jwt.getSubject());

        return ResponseEntity.ok(paymentService.captureMockPayment(providerPaymentId, buyerId));
    }

    @PostMapping("/{providerPaymentId}/fail")
    public ResponseEntity<PaymentResponse> fail(@AuthenticationPrincipal Jwt jwt, @PathVariable String providerPaymentId) {
        UUID buyerId = UUID.fromString(jwt.getSubject());

        return ResponseEntity.ok(paymentService.failMockPayment(providerPaymentId, buyerId));
    }
}
