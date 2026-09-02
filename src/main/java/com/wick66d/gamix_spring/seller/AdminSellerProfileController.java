package com.wick66d.gamix_spring.seller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/admin/seller")
class AdminSellerProfileController {
    private final SellerProfileService sellerProfileService;

    public AdminSellerProfileController(SellerProfileService sellerProfileService) {
        this.sellerProfileService = sellerProfileService;
    }
    @GetMapping("/profiles")
    @PreAuthorize("hasRole('ADMIN')")
    public Page<SellerProfileResponse> getPendingSellerProfiles(Pageable pageable){
        return sellerProfileService.getPendingProfiles(pageable);
    }

    @PostMapping("/{sellerId}/verify")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SellerProfileResponse> verifySellerProfile(@PathVariable UUID sellerId){
        return ResponseEntity.ok(sellerProfileService.verifyProfile(sellerId));
    }

    @PostMapping("/{sellerId}/reject")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SellerProfileResponse> rejectSellerProfile(@PathVariable UUID sellerId,
    @RequestBody String reason){
        return ResponseEntity.ok(sellerProfileService.rejectProfile(sellerId, reason));
    }

    @PostMapping("/{sellerId}/suspend")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SellerProfileResponse> suspendSellerProfile(@PathVariable UUID sellerId,
                                                                     @RequestBody String reason){
        return ResponseEntity.ok(sellerProfileService.suspendProfile(sellerId, reason));
    }
}
