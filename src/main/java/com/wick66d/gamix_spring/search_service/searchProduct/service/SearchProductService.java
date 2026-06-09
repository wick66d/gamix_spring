package com.wick66d.gamix_spring.search_service.searchProduct.service;

import com.wick66d.gamix_spring.global_enums.CategoryType;
import com.wick66d.gamix_spring.global_enums.MarketType;
import com.wick66d.gamix_spring.search_service.mappers.SearchMapper;
import com.wick66d.gamix_spring.search_service.searchProduct.NavbarEntry;
import com.wick66d.gamix_spring.search_service.searchProduct.entity.SearchProduct;
import com.wick66d.gamix_spring.search_service.searchProduct.dto.SearchProductDTO;
import com.wick66d.gamix_spring.search_service.searchProduct.repository.SearchProductRepository;
import com.wick66d.gamix_spring.search_service.searchProduct.searchCategory.SearchCategory;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.*;

@Service
public class SearchProductService {
    private final SearchProductRepository searchProductRepository;
    private final SearchMapper mapper;

    public SearchProductService(SearchProductRepository searchProductRepository, SearchMapper mapper) {
        this.searchProductRepository = searchProductRepository;
        this.mapper = mapper;
    }

//    For getting the product(game, software etc) and its available categories.
    public List<SearchProductDTO> getProductsAndCategories(@RequestParam String searchTerm, @RequestParam MarketType marketType){
        String sanitizedSearch = sanitizeSearch(searchTerm).toLowerCase();
        if(sanitizedSearch.isBlank() || sanitizedSearch.length() < 3){
            return List.of();
        }

        var result = searchProductRepository.findByMarketType(marketType)
                .stream().filter(product ->
                        product.getName().toLowerCase().contains(sanitizedSearch) ||
                                product.getCategories().stream().anyMatch(category ->
                                    category.getName().toLowerCase().contains(sanitizedSearch)
                            )
                ).toList();

        return mapper.productToDtoList(result);

    }
//    NAVBAR
//    Navbar categories - Account, Item, Currency, etc.
    public Map<CategoryType, List<NavbarEntry>> getNavbarEntries(MarketType marketType){
        Map<CategoryType, List<NavbarEntry>> kvp = new HashMap<>();
        Set<CategoryType> allowedTypes = marketType.getAllowedCategories();
        List<SearchProduct> products = this.searchProductRepository.findByMarketType(marketType);
        for(CategoryType allowedType : allowedTypes){
            kvp.put(allowedType, new ArrayList<NavbarEntry>());
        }
            for(SearchProduct product : products){
                for(SearchCategory category : product.getCategories()){
                    if(kvp.containsKey(category.getCategoryType())){
                        kvp.get(category.getCategoryType())
                                .add(new NavbarEntry(
                                        product.getId(),
                                        product.getName(),
                                        category.getId(),
                                        category.getName()));
                    }
                }
            }
        return kvp;
    }

//    INSIDE LISTINGS PAGE - WHEN SPECIFIED PRODUCT + CATEGORY TO VISIT
//    To change categories for the specific product - LoL RP -> dropdown -> change to LoL Skins
    public List<String> getCategoriesByProductId(Long productId, MarketType marketType){
        SearchProduct product = this.searchProductRepository.findSearchProductByMarketTypeAndId(marketType, productId);
        return product.getCategories().stream().map(SearchCategory::getName).toList();
    }




//  HELPER METHODS
    private String sanitizeSearch(String term){
        if(term == null || term.length() < 3 || term.isBlank()){
            return "";
        }

        String sanitizedSearch = term.replaceAll("[^\\w\\s]", " ").trim();

        if(sanitizedSearch.length() < 3 || sanitizedSearch.isBlank()){
            return "";
        }

        return sanitizedSearch;
    }







}
