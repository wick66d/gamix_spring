package com.wick66d.gamix_spring.search_service.searchListing;

import com.wick66d.gamix_spring.global_enums.MarketType;
import com.wick66d.gamix_spring.search_service.mappers.SearchMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Service
public class SearchListingService {
    private final SearchListingRepository searchListingRepository;
    private final SearchMapper mapper;

    public SearchListingService(SearchListingRepository searchListingRepository, SearchMapper mapper) {
        this.searchListingRepository = searchListingRepository;
        this.mapper = mapper;
    }

    public Page<SearchListingDTO> getListings(MarketType marketType, Long productId, Long categoryId, Pageable pageable){
        return this.searchListingRepository.getSearchListingsByMarketTypeAndProductIdAndCategoryId(
                marketType, productId, categoryId, pageable).map(mapper::toDto);
    }

    public Page<SearchListingDTO> getAllListings(MarketType marketType, Pageable pageable){
        return this.searchListingRepository.getSearchListingsByMarketType(marketType, pageable).map(mapper::toDto);
    }

    public SearchListingDTO getListingById(Long id){
        var listing = this.searchListingRepository.getSearchListingById(id);
        return mapper.toDto(listing);
    }

//    also method - get 5 additional listings of seller when on his listing-details page.

//    grab user id then filter listings by his
//    public List<SearchListingDTO> getMyListings(){
//
//    }
}
