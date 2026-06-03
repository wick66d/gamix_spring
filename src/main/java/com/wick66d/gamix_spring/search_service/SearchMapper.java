package com.wick66d.gamix_spring.search_service;

import com.wick66d.gamix_spring.events.ListingCreatedEvent;
import com.wick66d.gamix_spring.search_service.catalog.Catalog;
import com.wick66d.gamix_spring.search_service.catalog.CatalogDTO;
import com.wick66d.gamix_spring.search_service.catalog.Category;
import com.wick66d.gamix_spring.search_service.catalog.CategoryDTO;
import com.wick66d.gamix_spring.search_service.searchListing.SearchListing;
import com.wick66d.gamix_spring.search_service.searchListing.SearchListingDTO;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
public interface SearchMapper {
        SearchListing toEntity(SearchListingDTO dto);
        SearchListingDTO toDto(SearchListing listing);
        CatalogDTO catalogToDto(Catalog searchCatalog);
        CategoryDTO categoryToDto(Category searchCategory);
        List<CatalogDTO> catalogToDtoList(List<Catalog> searchCatalog);

}
