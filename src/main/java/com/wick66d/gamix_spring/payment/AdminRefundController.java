package com.wick66d.gamix_spring.payment;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/admin/refunds")
@PreAuthorize("hasRole('ADMIN')")
class AdminRefundController {
    private final RefundService refundService;

    AdminRefundController(RefundService refundService) {
        this.refundService = refundService;
    }

    @GetMapping("/failed")
    public Page<RefundResponse> getFailedRefunds(Pageable pageable) {
        return refundService.getFailedRefunds(pageable);
    }

    @PostMapping("/orders/{orderId}")
    public ResponseEntity<RefundResponse> refundCompletedOrder(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID orderId,
                                                               @RequestHeader("Idempotency-Key") UUID idempotencyKey,
                                                               @Valid @RequestBody RefundReasonRequest request) {
        UUID adminId = UUID.fromString(jwt.getSubject());

        return ResponseEntity.ok(refundService.refundCompletedOrder(orderId, idempotencyKey, adminId, request.reason()));
    }

    @PostMapping("/orders/{orderId}/retry")
    public ResponseEntity<RefundResponse> retryRefund(@PathVariable UUID orderId,
                                                      @RequestHeader("Idempotency-Key") UUID idempotencyKey) {
        return ResponseEntity.ok(refundService.retryRefund(orderId, idempotencyKey));
    }
}
