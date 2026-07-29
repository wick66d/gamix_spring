package com.wick66d.gamix_spring.search.searchProduct.controller;

import com.wick66d.gamix_spring.global_enums.CategoryType;
import com.wick66d.gamix_spring.global_enums.MarketType;
import com.wick66d.gamix_spring.search.searchProduct.NavbarEntry;
import com.wick66d.gamix_spring.search.searchProduct.dto.SearchProductDTO;
import com.wick66d.gamix_spring.search.searchProduct.searchCategory.SearchCategory;
import com.wick66d.gamix_spring.search.searchProduct.service.SearchProductService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/search/products")
public class SearchProductController {
    private final SearchProductService productService;
    public SearchProductController(SearchProductService catalogService) {
        this.productService = catalogService;
    }


    @GetMapping("/global")
    public ResponseEntity<List<SearchProductDTO>> getSearchResult(@RequestParam String searchTerm, @RequestParam MarketType marketType){
        return ResponseEntity.ok(this.productService.getProductsAndCategories(searchTerm, marketType));
    }

    @GetMapping("/navbar-categories")
    public ResponseEntity<Map<CategoryType, List<NavbarEntry>>> getNavbarEntries(@RequestParam MarketType marketType){
        return ResponseEntity.ok(this.productService.getNavbarEntries(marketType));
    }

    @GetMapping("/{productId}/categories")
    public ResponseEntity<List<SearchCategory>> getCategoriesByProductId(@PathVariable Long productId, @RequestParam MarketType marketType){
        return ResponseEntity.ok(this.productService.getCategoriesByProductId(productId, marketType));
    }

}
