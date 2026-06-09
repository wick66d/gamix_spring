package com.wick66d.gamix_spring.search_service.searchPlatform;

import com.wick66d.gamix_spring.search_service.searchRegion.SearchRegion;
import com.wick66d.gamix_spring.search_service.searchRegion.SearchRegionService;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;

@Controller
@RequestMapping("/search/platforms")
public class SearchPlatformController {
    private final SearchPlatformService searchPlatformService;

    public SearchPlatformController(SearchPlatformService searchPlatformService) {
        this.searchPlatformService = searchPlatformService;
    }

    @GetMapping("/{productId}")
    public ResponseEntity<List<SearchPlatform>> getActivePlatforms(@PathVariable Long productId){
        return ResponseEntity.ok(this.searchPlatformService.getActivePlatforms(productId));
    }
}
