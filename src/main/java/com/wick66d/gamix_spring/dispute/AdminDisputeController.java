package com.wick66d.gamix_spring.dispute;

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
@RequestMapping("/admin/disputes")
@PreAuthorize("hasRole('ADMIN')")
class AdminDisputeController {
    private final DisputeService disputeService;

    AdminDisputeController(DisputeService disputeService) {
        this.disputeService = disputeService;
    }

    @GetMapping
    public Page<DisputeResponse> getDisputes(@RequestParam(defaultValue = "SELLER_CONTESTED") DisputeStatus status,
                                             Pageable pageable) {
        return disputeService.getDisputes(status, pageable);
    }

    @PostMapping("/{disputeId}/resolve-for-buyer")
    public ResponseEntity<DisputeResponse> resolveForBuyer(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID disputeId,
                                                           @Valid @RequestBody ResolveDisputeRequest request) {
        UUID adminId = UUID.fromString(jwt.getSubject());

        return ResponseEntity.ok(disputeService.resolveForBuyer(disputeId, adminId, request.note()));
    }

    @PostMapping("/{disputeId}/resolve-for-seller")
    public ResponseEntity<DisputeResponse> resolveForSeller(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID disputeId,
                                                            @Valid @RequestBody ResolveDisputeRequest request) {
        UUID adminId = UUID.fromString(jwt.getSubject());

        return ResponseEntity.ok(disputeService.resolveForSeller(disputeId, adminId, request.note()));
    }
}
