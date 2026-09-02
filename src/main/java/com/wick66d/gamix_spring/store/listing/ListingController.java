package com.wick66d.gamix_spring.store.listing;

import com.wick66d.gamix_spring.store.listing.dtos.CreateListingDTO;
import com.wick66d.gamix_spring.store.listing.dtos.ListingDTO;
import com.wick66d.gamix_spring.store.listing.dtos.UpdateListingDTO;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/listings")
public class ListingController {
    private final ListingService listingService;

    public ListingController(ListingService listingService) {
        this.listingService = listingService;
    }
    @PostMapping("/create-listing")
    public ResponseEntity<ListingDTO> createListing(@AuthenticationPrincipal Jwt jwt, @RequestBody CreateListingDTO dto){
        UUID sellerId = UUID.fromString(jwt.getSubject());
        ListingDTO createdListing = this.listingService.createListing(dto, sellerId);
        return ResponseEntity.status(HttpStatus.CREATED).body(createdListing);
    }

    @PutMapping("/update-listing/{id}")
    public ResponseEntity<ListingDTO> updateListing(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id, @Valid @RequestBody UpdateListingDTO dto){
        UUID sellerId = UUID.fromString(jwt.getSubject());
        ListingDTO updatedListing = this.listingService.updateListing(sellerId, id, dto);

        return ResponseEntity.status(HttpStatus.OK).body(updatedListing);
    }

    @DeleteMapping("/delete-listing/{id}")
    public ResponseEntity<String> deleteListing(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id){
        UUID sellerId = UUID.fromString(jwt.getSubject());

        this.listingService.deleteListing(sellerId, id);

        return ResponseEntity.noContent().build();
    }

}
