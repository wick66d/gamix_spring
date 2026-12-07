package com.wick66d.gamix_spring.payout;

import com.wick66d.gamix_spring.seller.SellerEligibility;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/payout")
@ConditionalOnProperty(
        name = "gamix.payout.provider",
        havingValue = "mock"
)
public class PayoutController {
    private final PayoutService payoutService;
    private final SellerEligibility sellerEligibility;


    public PayoutController(PayoutService payoutService, SellerEligibility sellerEligibility) {
        this.payoutService = payoutService;
        this.sellerEligibility = sellerEligibility;
    }

    @PostMapping("/start")
    public ResponseEntity<PayoutResponse> startPayout(@AuthenticationPrincipal Jwt jwt, @RequestBody StartPayoutRequest startPayoutRequest,
                                                      @RequestHeader("Idempotency-Key") UUID idempotencyKey) {
        UUID sellerId = UUID.fromString(jwt.getSubject());
        sellerEligibility.requireVerifiedSeller(sellerId);

        PayoutResponse payoutResponse = payoutService.startPayout(sellerId, startPayoutRequest.amount(), idempotencyKey);

        return ResponseEntity.ok(payoutResponse);
    }

    @PostMapping("/capture/{providerPayoutId}")
    public ResponseEntity<PayoutResponse> captureMockPayout(@AuthenticationPrincipal Jwt jwt, @PathVariable String providerPayoutId) {
        UUID sellerId = UUID.fromString(jwt.getSubject());

        PayoutResponse payoutResponse = payoutService.captureMockPayout(providerPayoutId, sellerId);

        return ResponseEntity.ok(payoutResponse);
    }

    @PostMapping("/fail/{providerPayoutId}")
    public ResponseEntity<PayoutResponse> failMockPayout(@AuthenticationPrincipal Jwt jwt, @PathVariable String providerPayoutId, @RequestBody FailPayoutRequest failPayoutRequest
    ) {
        UUID sellerId = UUID.fromString(jwt.getSubject());

        PayoutResponse payoutResponse = payoutService.failMockPayout(providerPayoutId, sellerId, failPayoutRequest.failureReason());

        return ResponseEntity.ok(payoutResponse);
    }


}
