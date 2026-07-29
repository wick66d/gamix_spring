package com.wick66d.gamix_spring.search.searchRegion;

import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@Service
public class SearchRegionService {
    private final SearchRegionRepository searchRegionRepository;

    public SearchRegionService(SearchRegionRepository searchRegionRepository) {
        this.searchRegionRepository = searchRegionRepository;
    }
    public List<SearchRegion> getActiveRegions(@RequestParam Long productId){
        return this.searchRegionRepository.getSearchRegionByProductId(productId);
    }

}
