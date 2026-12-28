package com.wick66d.gamix_spring.payment;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/refunds/mock")
@Profile({"local", "test"})
@ConditionalOnProperty(
        name = "gamix.payment.provider",
        havingValue = "mock"
)
public class MockRefundController {
    private final RefundService refundService;

    MockRefundController(RefundService refundService) {
        this.refundService = refundService;
    }

    @PostMapping("/{providerRefundId}/succeed")
    public ResponseEntity<RefundResponse> succeed(@AuthenticationPrincipal Jwt jwt, @PathVariable String providerRefundId) {
        UUID buyerId = UUID.fromString(jwt.getSubject());

        return ResponseEntity.ok(refundService.captureMockRefund(providerRefundId, buyerId));
    }

    @PostMapping("/{providerRefundId}/fail")
    public ResponseEntity<RefundResponse> fail(@AuthenticationPrincipal Jwt jwt, @PathVariable String providerRefundId, @RequestBody RefundFailureReason reason) {
        UUID buyerId = UUID.fromString(jwt.getSubject());

        return ResponseEntity.ok(refundService.failMockRefund(providerRefundId, buyerId, reason.reason()));
    }
}