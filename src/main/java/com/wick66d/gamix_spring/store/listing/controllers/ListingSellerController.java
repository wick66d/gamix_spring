package com.wick66d.gamix_spring.store.listing.controllers;

import com.wick66d.gamix_spring.store.listing.dtos.CreateListingDTO;
import com.wick66d.gamix_spring.store.listing.dtos.ListingDTO;
import com.wick66d.gamix_spring.store.listing.dtos.UpdateListingDTO;
import com.wick66d.gamix_spring.store.listing.entities.ListingReasonRequest;
import com.wick66d.gamix_spring.store.listing.services.ListingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/seller/listings")
public class ListingSellerController {
    private final ListingService listingService;

    public ListingSellerController(ListingService listingService) {
        this.listingService = listingService;
    }
    @PostMapping()
    public ResponseEntity<ListingDTO> createListing(@AuthenticationPrincipal Jwt jwt, @RequestBody @Valid CreateListingDTO dto){
        UUID sellerId = UUID.fromString(jwt.getSubject());
        ListingDTO createdListing = this.listingService.createDraftListing(dto, sellerId);
        return ResponseEntity.status(HttpStatus.CREATED).body(createdListing);
    }

    @PatchMapping("/{id}")
    public ResponseEntity<ListingDTO> updateListing(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id, @Valid @RequestBody UpdateListingDTO dto){
        UUID sellerId = UUID.fromString(jwt.getSubject());
        ListingDTO updatedListing = this.listingService.updateOwnListing(sellerId, id, dto);
        return ResponseEntity.status(HttpStatus.OK).body(updatedListing);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteBySeller(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id, @RequestBody ListingReasonRequest req){
        UUID sellerId = UUID.fromString(jwt.getSubject());

        this.listingService.deleteOwnListing(sellerId, req.reason(), id);

        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{listingId}/submission")
    public ResponseEntity<Void> submitForReview(@AuthenticationPrincipal Jwt jwt, @PathVariable Long listingId){
        UUID sellerId = UUID.fromString(jwt.getSubject());
        this.listingService.submitOwnReview(sellerId, listingId);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{listingId}/pause")
    public ResponseEntity<Void> pauseListing(@AuthenticationPrincipal Jwt jwt,
                                             @PathVariable Long listingId,
                                             @RequestBody ListingReasonRequest req){
        UUID sellerId = UUID.fromString(jwt.getSubject());
        this.listingService.pauseOwnListing(sellerId, listingId, req.reason());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("{listingId}/resume")
    public ResponseEntity<Void> resumeListing(@AuthenticationPrincipal Jwt jwt,
                                             @PathVariable Long listingId){
        UUID sellerId = UUID.fromString(jwt.getSubject());
        this.listingService.resumeOwnListing(sellerId, listingId);
        return ResponseEntity.noContent().build();

    }

}
