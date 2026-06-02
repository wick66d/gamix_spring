package com.wick66d.gamix_spring.search_service.searchListing;

import org.mapstruct.Mapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
public class SearchListingController {
    private final SearchListingService searchListingService;

    public SearchListingController(SearchListingService searchListingService) {
        this.searchListingService = searchListingService;
    }

    @GetMapping("/listings")
    public Page<SearchListingDTO> getListingsByCategoryId(@RequestParam Long categoryId, Pageable pageable){
        return this.searchListingService.getListingsByCategoryId(categoryId, pageable);
    }

    @GetMapping("/listing/{listingId}")
    public SearchListingDTO getListing(@PathVariable Long listingId){
        return this.searchListingService.getListingById(listingId);
    }
}
