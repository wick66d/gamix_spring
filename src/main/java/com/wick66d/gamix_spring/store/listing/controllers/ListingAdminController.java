package com.wick66d.gamix_spring.store.listing.controllers;

import com.wick66d.gamix_spring.store.listing.dtos.ListingDTO;
import com.wick66d.gamix_spring.store.listing.entities.ListingReasonRequest;
import com.wick66d.gamix_spring.store.listing.services.ListingService;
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
@RequestMapping("/admin/listings")
@PreAuthorize("hasRole('ADMIN')")
public class ListingAdminController {
    private final ListingService listingService;

    public ListingAdminController(ListingService listingService) {
        this.listingService = listingService;
    }

    @GetMapping("/pending")
    public Page<ListingDTO> getPendingListings(Pageable pageable) {
        return listingService.getPendingListings(pageable);
    }

    @GetMapping("/pending/{listingId}")
    public ListingDTO getPendingListing(@PathVariable Long listingId) {
        return listingService.getPendingListing(listingId);
    }

    @PostMapping("/{listingId}/resume")
    public ResponseEntity<Void> resumeListing(@AuthenticationPrincipal Jwt jwt, @PathVariable Long listingId) {
        UUID adminId = UUID.fromString(jwt.getSubject());
        listingService.resumeListing(listingId, adminId);
        return ResponseEntity.noContent().build();

    }

    @PostMapping("/{listingId}/pause")
    public ResponseEntity<Void> pauseListing(@AuthenticationPrincipal Jwt jwt,
                                             @PathVariable Long listingId,
                                             @Valid @RequestBody ListingReasonRequest req) {
        UUID adminId = UUID.fromString(jwt.getSubject());
        listingService.pauseListing(adminId, listingId, req.reason());
        return ResponseEntity.noContent().build();

    }

    @PostMapping("/{listingId}/approve")
    public ResponseEntity<Void> approveListing(@AuthenticationPrincipal Jwt jwt,
                                               @PathVariable Long listingId) {
        UUID adminId = UUID.fromString(jwt.getSubject());
        listingService.approveListing(listingId, adminId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{listingId}/reject")
    public ResponseEntity<Void> rejectListing(@AuthenticationPrincipal Jwt jwt,
                                              @PathVariable Long listingId,
                                              @Valid @RequestBody ListingReasonRequest req) {
        UUID adminId = UUID.fromString(jwt.getSubject());
        listingService.rejectListing(adminId, listingId, req.reason());
        return ResponseEntity.noContent().build();

    }

    @PostMapping("/{listingId}/delete")
    public ResponseEntity<Void> softDeleteListing(@AuthenticationPrincipal Jwt jwt,
                                                  @PathVariable Long listingId,
                                                  @Valid @RequestBody ListingReasonRequest req) {
        UUID adminId = UUID.fromString(jwt.getSubject());
        listingService.softDeleteListing(adminId, req.reason(), listingId);
        return ResponseEntity.noContent().build();

    }

}
