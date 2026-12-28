package com.wick66d.gamix_spring.dispute;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
class DisputeController {
    private final DisputeService disputeService;

    DisputeController(DisputeService disputeService) {
        this.disputeService = disputeService;
    }

    @PostMapping("/orders/{orderId}/dispute")
    public ResponseEntity<DisputeResponse> openDispute(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID orderId,
                                                       @Valid @RequestBody OpenDisputeRequest request) {
        UUID buyerId = UUID.fromString(jwt.getSubject());
        DisputeResponse response = disputeService.openDispute(orderId, buyerId, request.reason(), request.evidence());

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/orders/{orderId}/dispute")
    public ResponseEntity<DisputeResponse> getOrderDispute(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID orderId) {
        UUID userId = UUID.fromString(jwt.getSubject());

        return ResponseEntity.ok(disputeService.getOrderDispute(orderId, userId));
    }

    @GetMapping("/seller/disputes")
    public Page<DisputeResponse> getSellerDisputes(@AuthenticationPrincipal Jwt jwt,
                                                   @RequestParam(defaultValue = "OPEN") DisputeStatus status,
                                                   Pageable pageable) {
        UUID sellerId = UUID.fromString(jwt.getSubject());

        return disputeService.getSellerDisputes(sellerId, status, pageable);
    }

    @PostMapping("/seller/disputes/{disputeId}/accept")
    public ResponseEntity<DisputeResponse> acceptDispute(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID disputeId) {
        UUID sellerId = UUID.fromString(jwt.getSubject());

        return ResponseEntity.ok(disputeService.acceptDispute(disputeId, sellerId));
    }

    @PostMapping("/seller/disputes/{disputeId}/contest")
    public ResponseEntity<DisputeResponse> contestDispute(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID disputeId,
                                                          @Valid @RequestBody ContestDisputeRequest request) {
        UUID sellerId = UUID.fromString(jwt.getSubject());

        return ResponseEntity.ok(disputeService.contestDispute(disputeId, sellerId, request.response()));
    }
}
