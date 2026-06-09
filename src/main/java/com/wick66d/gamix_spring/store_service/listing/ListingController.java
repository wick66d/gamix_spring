package com.wick66d.gamix_spring.store_service.listing;

import com.wick66d.gamix_spring.store_service.category.CategoryRepository;
import com.wick66d.gamix_spring.store_service.listing.dtos.CreateListingDTO;
import com.wick66d.gamix_spring.store_service.listing.dtos.ListingDTO;
import com.wick66d.gamix_spring.store_service.listing.dtos.UpdateListingDTO;
import com.wick66d.gamix_spring.store_service.platform.PlatformRepository;
import com.wick66d.gamix_spring.store_service.product.ProductRepository;
import com.wick66d.gamix_spring.store_service.region.RegionRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/listings")
public class ListingController {
    private final ListingService listingService;

    public ListingController(ListingService listingService) {
        this.listingService = listingService;
    }

    @GetMapping("/{id}")
    public ResponseEntity<ListingDTO> getListingById(@PathVariable Long id){
        return ResponseEntity.ok().body(this.listingService.getById(id));
    }

    @PostMapping("/create-listing")
    public ResponseEntity<ListingDTO> createListing(@RequestBody CreateListingDTO dto){
        ListingDTO createdListing = this.listingService.createListing(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(createdListing);
    }

    @PutMapping("/update-listing/{id}")
    public ResponseEntity<ListingDTO> updateListing(@PathVariable Long id, @Valid @RequestBody UpdateListingDTO dto){
        ListingDTO updatedListing = this.listingService.updateListing(id, dto);

        return ResponseEntity.status(HttpStatus.NO_CONTENT).body(updatedListing);
    }

    @DeleteMapping("/delete-listing/{id}")
    public ResponseEntity<String> deleteListing(@PathVariable Long id){
        this.listingService.deleteListing(id);

        return ResponseEntity.noContent().build();
    }

}
