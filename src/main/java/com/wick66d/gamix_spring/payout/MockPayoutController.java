package com.wick66d.gamix_spring.payout;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/payout")
@Profile({"local", "test"})
@ConditionalOnProperty(name = "gamix.payout.provider", havingValue = "mock")
class MockPayoutController {
    private final PayoutService payoutService;

    MockPayoutController(PayoutService payoutService) {
        this.payoutService = payoutService;
    }

    @PostMapping("/capture/{providerPayoutId}")
    public ResponseEntity<PayoutResponse> captureMockPayout(@AuthenticationPrincipal Jwt jwt, @PathVariable String providerPayoutId) {
        UUID sellerId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(payoutService.captureMockPayout(providerPayoutId, sellerId));
    }

    @PostMapping("/fail/{providerPayoutId}")
    public ResponseEntity<PayoutResponse> failMockPayout(@AuthenticationPrincipal Jwt jwt, @PathVariable String providerPayoutId, @RequestBody FailPayoutRequest failPayoutRequest
    ) {
        UUID sellerId = UUID.fromString(jwt.getSubject());

        return ResponseEntity.ok(payoutService.failMockPayout(providerPayoutId, sellerId, failPayoutRequest.failureReason()));
    }
}
