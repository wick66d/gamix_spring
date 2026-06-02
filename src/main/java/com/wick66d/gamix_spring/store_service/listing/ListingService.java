package com.wick66d.gamix_spring.store_service.listing;

import com.wick66d.gamix_spring.exception.*;
import com.wick66d.gamix_spring.store_service.category.CategoryRepository;
import com.wick66d.gamix_spring.store_service.category.entities.Category;
import com.wick66d.gamix_spring.store_service.listing.dtos.CreateListingDTO;
import com.wick66d.gamix_spring.store_service.listing.dtos.ListingDTO;
import com.wick66d.gamix_spring.store_service.listing.dtos.UpdateListingDTO;
import com.wick66d.gamix_spring.store_service.listing.entities.Listing;
import com.wick66d.gamix_spring.store_service.platform.Platform;
import com.wick66d.gamix_spring.store_service.platform.PlatformRepository;
import com.wick66d.gamix_spring.store_service.product.ProductRepository;
import com.wick66d.gamix_spring.store_service.product.entities.Product;
import com.wick66d.gamix_spring.store_service.region.Region;
import com.wick66d.gamix_spring.store_service.region.RegionRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.UUID;

@Service
public class ListingService {
    private final ListingRepository listingRepository;
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final PlatformRepository platformRepository;
    private final RegionRepository regionRepository;
    private final StoreMapper mapper;

    public ListingService(ListingRepository listingRepository, PlatformRepository platformRepository, RegionRepository regionRepository, ProductRepository productRepository, CategoryRepository categoryRepository, StoreMapper mapper) {
        this.listingRepository = listingRepository;
        this.platformRepository = platformRepository;
        this.regionRepository = regionRepository;
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.mapper = mapper;
    }

    public ListingDTO createListing(CreateListingDTO dto){
        Product product = getProduct(dto.productId());
        Category category = getCategory(dto.categoryId());
        Platform platform = getPlatform(dto.platformId());
        Region region = getRegion(dto.regionId());

        Listing listing = mapper.toEntity(dto);
        listing.setProduct(product);
        listing.setCategory(category);
        listing.setPlatform(platform);
        listing.setRegion(region);

        listingRepository.save(listing);
        return mapper.toDto(listing);
    }

    public ListingDTO updateListing(Long id, UpdateListingDTO dto){
        Listing listing = this.listingRepository
                    .findById(id)
                        .orElseThrow(() -> new ListingNotFoundException("Listing to update not found."));

        if(dto.price() != null && dto.price().compareTo(BigDecimal.ZERO) < 0){
            throw new InvalidPriceException("Price cannot be negative.");
        }

        if(dto.title() != null && listingRepository.existsByTitle(dto.title())){
            throw new DuplicateListingException("Listing with the same title exists.");
        }

        this.mapper.updateListing(dto, listing);

        return this.mapper.toDto(listing);
    }

    public void deleteListing(Long id){
        Listing listing = this.listingRepository
                .findById(id)
                .orElseThrow(() -> new ListingNotFoundException("Listing with the specified id was not found."));
        this.listingRepository.deleteById(id);
    }
    private Product getProduct(Long id){
        return this.productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException("The product for this listing is not found."));
    }

    private Category getCategory(Long id){
        return this.categoryRepository.findById(id)
                .orElseThrow(() -> new CategoryMismatchException("This category is not valid for the listing."));
    }

    private Platform getPlatform(Long id){
        return this.platformRepository.findById(id)
                .orElseThrow(() -> new PlatformNotSupportedException("This platform is not supported for the listing."));
    }

    private Region getRegion(Long id){
        return this.regionRepository.findById(id)
                .orElseThrow(() -> new RegionNotSupportedException("This region is not supported for the listing."));
    }
}
