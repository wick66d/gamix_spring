package com.wick66d.gamix_spring.search_service;

import com.wick66d.gamix_spring.search_service.catalog.Catalog;
import com.wick66d.gamix_spring.search_service.catalog.CatalogDTO;
import com.wick66d.gamix_spring.search_service.catalog.Category;
import com.wick66d.gamix_spring.search_service.catalog.CategoryDTO;
import com.wick66d.gamix_spring.search_service.searchListing.SearchListing;
import com.wick66d.gamix_spring.search_service.searchListing.SearchListingDTO;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.NullValuePropertyMappingStrategy;

import java.util.List;

@Mapper(componentModel = "spring")
public interface SearchMapper {
        @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE) //ignores null values - which dont get updated.
//        void updateListing(UpdateListingDTO dto, @MappingTarget Listing listing);
        SearchListing toEntity(SearchListingDTO dto);
        SearchListingDTO toDto(SearchListing listing);
        CatalogDTO catalogToDto(Catalog searchCatalog);
        CategoryDTO categoryToDto(Category searchCategory);
        List<CatalogDTO> catalogToDtoList(List<Catalog> searchCatalog);

}
