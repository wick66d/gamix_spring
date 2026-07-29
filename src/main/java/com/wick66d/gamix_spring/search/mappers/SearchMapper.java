package com.wick66d.gamix_spring.search.mappers;

import com.wick66d.gamix_spring.search.searchListing.SearchListing;
import com.wick66d.gamix_spring.search.searchListing.SearchListingDTO;
import com.wick66d.gamix_spring.search.searchProduct.dto.SearchProductDTO;
import com.wick66d.gamix_spring.search.searchProduct.entity.SearchProduct;
import com.wick66d.gamix_spring.search.searchProduct.searchCategory.SearchCategory;
import com.wick66d.gamix_spring.search.searchProduct.searchCategory.SearchCategoryDTO;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
public interface SearchMapper {
        SearchListing toEntity(SearchListingDTO dto);
        SearchListingDTO toDto(SearchListing listing);
        SearchProductDTO productToDto(SearchProduct searchProduct);
        SearchCategoryDTO categoryToDto(SearchCategory searchCategory);
        List<SearchProductDTO> productToDtoList(List<SearchProduct> searchProduct);

}
