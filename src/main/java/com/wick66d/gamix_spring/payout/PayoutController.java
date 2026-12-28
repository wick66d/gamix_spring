package com.wick66d.gamix_spring.payout;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/payout")
public class PayoutController {
    private final PayoutService payoutService;


    public PayoutController(PayoutService payoutService) {
        this.payoutService = payoutService;
    }

    @PostMapping("/start")
    public ResponseEntity<PayoutResponse> startPayout(@AuthenticationPrincipal Jwt jwt, @RequestBody StartPayoutRequest startPayoutRequest,
                                                      @RequestHeader("Idempotency-Key") UUID idempotencyKey) {
        UUID sellerId = UUID.fromString(jwt.getSubject());

        PayoutResponse payoutResponse = payoutService.startPayout(sellerId, startPayoutRequest.amount(), idempotencyKey);

        return ResponseEntity.ok(payoutResponse);
    }


}
