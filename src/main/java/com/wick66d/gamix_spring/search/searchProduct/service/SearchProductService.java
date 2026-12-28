package com.wick66d.gamix_spring.search.searchProduct.service;

import com.wick66d.gamix_spring.exception.ProductNotFoundException;
import com.wick66d.gamix_spring.search.mappers.SearchMapper;
import com.wick66d.gamix_spring.search.searchCategory.SearchCategory;
import com.wick66d.gamix_spring.search.searchProduct.NavbarEntry;
import com.wick66d.gamix_spring.search.searchProduct.dto.SearchProductDTO;
import com.wick66d.gamix_spring.search.searchProduct.entity.SearchProduct;
import com.wick66d.gamix_spring.search.searchProduct.repository.SearchProductRepository;
import com.wick66d.gamix_spring.search.utils.Utils;
import com.wick66d.gamix_spring.store.CategoryType;
import com.wick66d.gamix_spring.store.MarketType;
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
    public List<SearchProductDTO> getProductsAndCategories(@RequestParam String searchTerm, @RequestParam MarketType marketType) {
        String sanitizedSearch = Utils.sanitizeSearch(searchTerm).toLowerCase();
        if (sanitizedSearch.isBlank() || sanitizedSearch.length() < 3) {
            return List.of();
        }

        var result = searchProductRepository.findByMarketType(marketType)
                .stream().filter(product ->
                        product.getName().toLowerCase().contains(sanitizedSearch)
                                || (product.getKeywords() != null && product.getKeywords().stream()
                                .anyMatch(kw -> kw != null && kw.toLowerCase().contains(sanitizedSearch)))
                                || (product.getCategories() != null && product.getCategories().stream()
                                .anyMatch(cat -> cat.getName().toLowerCase().contains(sanitizedSearch)))
                ).toList();
        return mapper.productToDtoList(result);

    }

    //    NAVBAR
//    Navbar categories - Account, Item, Currency, etc.
    public Map<CategoryType, List<NavbarEntry>> getNavbarEntries(MarketType marketType) {
        Map<CategoryType, List<NavbarEntry>> kvp = new HashMap<>();
        Set<CategoryType> allowedTypes = marketType.getAllowedCategories();
        List<SearchProduct> products = this.searchProductRepository.findByMarketType(marketType);
        for (CategoryType allowedType : allowedTypes) {
            kvp.put(allowedType, new ArrayList<>());
        }
        for (SearchProduct product : products) {
            for (SearchCategory category : product.getCategories()) {
                if (kvp.containsKey(category.getCategoryType())) {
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
    public List<SearchCategory> getCategoriesByProductId(Long productId, MarketType marketType) {
        SearchProduct product = this.searchProductRepository.findSearchProductByMarketTypeAndId(marketType, productId);
        if (product == null) {
            throw new ProductNotFoundException("Product not found");
        }

        return product.getCategories() == null ? List.of() : product.getCategories();
    }


}
