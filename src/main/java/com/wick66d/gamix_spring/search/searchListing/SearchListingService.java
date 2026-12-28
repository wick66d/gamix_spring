package com.wick66d.gamix_spring.search.searchListing;

import com.wick66d.gamix_spring.exception.ListingNotFoundException;
import com.wick66d.gamix_spring.search.mappers.SearchMapper;
import com.wick66d.gamix_spring.store.InventoryStatus;
import com.wick66d.gamix_spring.store.ListingStatus;
import com.wick66d.gamix_spring.store.MarketType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

import static com.wick66d.gamix_spring.search.utils.Utils.sanitizeSearch;

@Service
public class SearchListingService {
    private final SearchListingRepository searchListingRepository;
    private final SearchMapper mapper;

    public SearchListingService(SearchListingRepository searchListingRepository, SearchMapper mapper) {
        this.searchListingRepository = searchListingRepository;
        this.mapper = mapper;
    }

    public Page<SearchListingDTO> getListings(MarketType marketType, Long productId,
                                              Long categoryId, List<Long> regions,
                                              List<Long> platforms, String searchTerm, Pageable pageable) {
        if (regions != null && regions.isEmpty()) regions = null;
        if (platforms != null && platforms.isEmpty()) platforms = null;
        String sanitized = searchTerm == null ? null : sanitizeSearch(searchTerm);
        String search = (sanitized == null || sanitized.isBlank()) ? null : sanitized.toLowerCase();
        return this.searchListingRepository
                .findSearchListings(marketType, productId, categoryId, regions, platforms, search, pageable)
                .map(mapper::toDto);
    }

    public SearchListingDTO getListingById(Long id) {
        SearchListing listing = this.searchListingRepository.findById(id)
                .orElseThrow(() -> new ListingNotFoundException("Listing not found"));
        return mapper.toDto(listing);
    }

    public List<SearchListingDTO> getMoreListingsFromSeller(UUID sellerId, Long currentListingId) {
        return searchListingRepository
                .findTop5BySellerIdAndIdNotAndInventoryStatusAndStatus(sellerId, currentListingId, InventoryStatus.AVAILABLE, ListingStatus.ACTIVE)
                .stream()
                .map(mapper::toDto)
                .toList();
    }


}
