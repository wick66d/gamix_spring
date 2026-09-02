package com.wick66d.gamix_spring.seller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/seller")
public class SellerProfileController {
    private final SellerProfileService sellerProfileService;

    public SellerProfileController(SellerProfileService sellerProfileService) {
        this.sellerProfileService = sellerProfileService;
    }
    @PostMapping("/create")
    public ResponseEntity<SellerProfileResponse> createSellerProfile(@AuthenticationPrincipal Jwt jwt){
        UUID userId = UUID.fromString(jwt.getSubject());

        return ResponseEntity.ok(sellerProfileService.createProfile(userId));
    }

    @GetMapping("/me")
    public ResponseEntity<SellerProfileResponse> getSellerProfile(@AuthenticationPrincipal Jwt jwt){
        UUID userId = UUID.fromString(jwt.getSubject());

        return ResponseEntity.ok(sellerProfileService.getMyProfile(userId));
    }

    @PostMapping("/submit-for-review")
    public ResponseEntity<SellerProfileResponse> submitForReview(@AuthenticationPrincipal Jwt jwt){
        UUID userId = UUID.fromString(jwt.getSubject());

        return ResponseEntity.ok(sellerProfileService.submitForReview(userId));
    }
}
