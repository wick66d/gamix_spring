package com.wick66d.gamix_spring.search_service.searchRegion;

import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;

@Controller
@RequestMapping("/search/regions")
public class SearchRegionController {
    private final SearchRegionService searchRegionService;

    public SearchRegionController(SearchRegionService searchRegionService) {
        this.searchRegionService = searchRegionService;
    }

    @GetMapping("/{productId}")
    public ResponseEntity<List<SearchRegion>> getActiveRegions(@PathVariable Long productId){
        return ResponseEntity.ok(this.searchRegionService.getActiveRegions(productId));
    }
}
