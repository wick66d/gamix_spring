package com.wick66d.gamix_spring.search_service.catalog;

import com.wick66d.gamix_spring.global_enums.CategoryType;
import com.wick66d.gamix_spring.global_enums.MarketType;
import com.wick66d.gamix_spring.search_service.SearchMapper;
import com.wick66d.gamix_spring.search_service.searchPlatform.SearchPlatform;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.UUID;

@Service
public class CatalogService {
    private final CatalogRepository catalogRepository;
    private final SearchMapper mapper;

    public CatalogService(CatalogRepository catalogRepository, SearchMapper mapper) {
        this.catalogRepository = catalogRepository;
        this.mapper = mapper;
    }

    public List<CatalogDTO> getCatalog(@RequestParam String searchTerm, @RequestParam MarketType marketType){
        String sanitizedSearch = sanitizeSearch(searchTerm).toLowerCase();
        if(sanitizedSearch.isBlank() || sanitizedSearch.length() < 3){
            return List.of();
        }

        var result = catalogRepository.findByMarketType(marketType)
                .stream().filter(catalog ->
                    catalog.getProductName().toLowerCase().contains(searchTerm) ||
                            catalog.getCategories().stream().anyMatch(category ->
                                category.getName().toLowerCase().contains(searchTerm)
                            )
                ).toList();

        return mapper.catalogToDtoList(result);

    }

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

//    when selected product + category??
//    public PagedResult<SearchListingDTO> getListings(Integer categoryId, @RequestParam Filters filters){
//
//    }



    private List<CategoryType> getTypes(MarketType marketType){
        if(marketType == MarketType.INGAME){
            return MarketType.INGAME.getAllowedCategories();
        }
        else {
            return MarketType.DIGITAL.getAllowedCategories();
        }
    }


}
