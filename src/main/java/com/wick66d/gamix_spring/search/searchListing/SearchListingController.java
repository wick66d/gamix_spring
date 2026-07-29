package com.wick66d.gamix_spring.search.searchListing;

import com.wick66d.gamix_spring.global_enums.MarketType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/search")
public class SearchListingController {
    private final SearchListingService searchListingService;

    public SearchListingController(SearchListingService searchListingService) {
        this.searchListingService = searchListingService;
    }

    @GetMapping("/listings/{productId}/{categoryId}")
    public Page<SearchListingDTO> getListings(@RequestParam MarketType marketType,
                                              @PathVariable Long productId,
                                              @PathVariable Long categoryId,
                                              @RequestParam(required = false) List<Long> regions,
                                              @RequestParam(required = false) List<Long> platforms,
                                              @RequestParam(required = false) String searchTerm,
                                              Pageable pageable){
        return this.searchListingService.getListings(marketType, productId, categoryId, regions, platforms, searchTerm, pageable);
    }

    @GetMapping("/listing/{listingId}")
    public SearchListingDTO getListingById(@PathVariable Long listingId){
        return this.searchListingService.getListingById(listingId);
    }

    @GetMapping("/{sellerId}/{currentListingId}/more-listings")
    public ResponseEntity<List<SearchListingDTO>> getMoreListingsFromSeller(@PathVariable UUID sellerId,
                                                                            @PathVariable Long currentListingId){
        return ResponseEntity.ok(this.searchListingService.getMoreListingsFromSeller(sellerId, currentListingId));
    }
}
