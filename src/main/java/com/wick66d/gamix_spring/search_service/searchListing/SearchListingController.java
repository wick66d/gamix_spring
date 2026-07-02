package com.wick66d.gamix_spring.search_service.searchListing;

import com.wick66d.gamix_spring.global_enums.MarketType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/search")
public class SearchListingController {
    private final SearchListingService searchListingService;

    public SearchListingController(SearchListingService searchListingService) {
        this.searchListingService = searchListingService;
    }

    @GetMapping("/listings")
    public Page<SearchListingDTO> getListings(@RequestParam MarketType marketType, @RequestParam Long productId,
                                              @RequestParam Long categoryId, Pageable pageable){
        return this.searchListingService.getListings(marketType, productId, categoryId, pageable);
    }

    @GetMapping("/alllistings")
    public Page<SearchListingDTO> getAllListings(@RequestParam MarketType marketType, Pageable pageable){
        return this.searchListingService.getAllListings(marketType, pageable);
    }

    @GetMapping("/listing/{listingId}")
    public SearchListingDTO getListingById(@PathVariable Long listingId){
        return this.searchListingService.getListingById(listingId);
    }
}
