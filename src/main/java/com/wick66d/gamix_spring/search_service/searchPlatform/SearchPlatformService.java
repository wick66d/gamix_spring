package com.wick66d.gamix_spring.search_service.searchPlatform;

import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.UUID;
@Service
public class SearchPlatformService {
    private final SearchPlatformRepository searchPlatformRepository;

    public SearchPlatformService(SearchPlatformRepository searchPlatformRepository) {
        this.searchPlatformRepository = searchPlatformRepository;
    }
    public List<SearchPlatform> getActivePlatforms(@RequestParam Long productId){
        return this.searchPlatformRepository.getSearchPlatformByProductId(productId);
    }
}
