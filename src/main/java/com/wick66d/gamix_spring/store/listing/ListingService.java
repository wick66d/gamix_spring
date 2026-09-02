package com.wick66d.gamix_spring.store.listing;

import com.wick66d.gamix_spring.events.ListingCreatedEvent;
import com.wick66d.gamix_spring.events.ListingDeletedEvent;
import com.wick66d.gamix_spring.events.ListingUpdatedEvent;
import com.wick66d.gamix_spring.exception.*;
import com.wick66d.gamix_spring.identity.entities.User;
import com.wick66d.gamix_spring.identity.repository.UserRepository;
import com.wick66d.gamix_spring.rabbitMQ.OutboxService;
import com.wick66d.gamix_spring.seller.SellerEligibility;
import com.wick66d.gamix_spring.store.category.CategoryRepository;
import com.wick66d.gamix_spring.store.category.entities.Category;
import com.wick66d.gamix_spring.store.listing.dtos.CreateListingDTO;
import com.wick66d.gamix_spring.store.listing.dtos.ListingDTO;
import com.wick66d.gamix_spring.store.listing.dtos.UpdateListingDTO;
import com.wick66d.gamix_spring.store.listing.entities.Listing;
import com.wick66d.gamix_spring.store.mapper.StoreEventMapper;
import com.wick66d.gamix_spring.store.mapper.StoreMapper;
import com.wick66d.gamix_spring.store.platform.Platform;
import com.wick66d.gamix_spring.store.platform.PlatformRepository;
import com.wick66d.gamix_spring.store.product.ProductRepository;
import com.wick66d.gamix_spring.store.product.entities.Product;
import com.wick66d.gamix_spring.store.region.Region;
import com.wick66d.gamix_spring.store.region.RegionRepository;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Slf4j
@Service
public class ListingService {
    private final ListingRepository listingRepository;
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final PlatformRepository platformRepository;
    private final RegionRepository regionRepository;
    private final UserRepository userRepository;
    private final SellerEligibility sellerEligibility;
    private final StoreMapper mapper;
    private final StoreEventMapper eventMapper;
    private final OutboxService outboxService;

    public ListingService(ListingRepository listingRepository, PlatformRepository platformRepository, RegionRepository regionRepository,
                          ProductRepository productRepository, CategoryRepository categoryRepository, UserRepository userRepository, SellerEligibility sellerEligibility, StoreMapper mapper, StoreEventMapper eventMapper, OutboxService outboxService) {
        this.listingRepository = listingRepository;
        this.platformRepository = platformRepository;
        this.regionRepository = regionRepository;
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
        this.sellerEligibility = sellerEligibility;
        this.mapper = mapper;
        this.eventMapper = eventMapper;
        this.outboxService = outboxService;
    }

    @Transactional
    //Role Seller only
    public ListingDTO createListing(CreateListingDTO dto, UUID sellerId){
        sellerEligibility.requireVerifiedSeller(sellerId);

        User seller = userRepository.getReferenceById(sellerId);

        Product product = getProduct(dto.productId());
        Category category = getCategory(dto.categoryId());
        Platform platform = getPlatform(dto.platformId());
        Region region = getRegion(dto.regionId());

        Listing listing = mapper.toEntity(dto);
        listing.setSeller(seller);
        listing.setProduct(product);
        listing.setCategory(category);
        listing.setPlatform(platform);
        listing.setRegion(region);
        Listing savedListing = listingRepository.save(listing);
        ListingCreatedEvent event = eventMapper.toListingCreatedEvent(savedListing);

        outboxService.saveEvent(
                "Listing",
                savedListing.getId(),
                "ListingCreatedEvent",
                event
        );

        return mapper.toDto(savedListing);
    }

    @Transactional
    public ListingDTO updateListing(UUID sellerId, Long id, UpdateListingDTO dto){
        sellerEligibility.requireVerifiedSeller(sellerId);


        Listing listing = this.listingRepository
                    .findByIdAndSeller_Id(id, sellerId)
                        .orElseThrow(() -> new ListingNotFoundException("Listing to update not found."));

        if(dto.title() != null && !dto.title().equals(listing.getTitle())){
            if(listingRepository.existsByTitle(dto.title())){
                throw new DuplicateListingException("Listing with the same title exists.");
            }
        }

        if(dto.platformId() != null && !dto.platformId().equals(listing.getPlatform().getId())){
            Platform platform = this.platformRepository.findById(dto.platformId())
                    .orElseThrow(() -> new PlatformNotSupportedException("Specified platform doesn't exist"));
            listing.setPlatform(platform);
        }

        if(dto.regionId() != null && !dto.regionId().equals(listing.getRegion().getId())){
            Region region = this.regionRepository.findById(dto.regionId())
                    .orElseThrow(() -> new RegionNotSupportedException("Specified region doesn't exist"));
            listing.setRegion(region);
        }

        this.mapper.updateListing(dto, listing);
        Listing updatedListing = listingRepository.save(listing);
        ListingUpdatedEvent event = this.eventMapper.toListingUpdatedEvent(updatedListing);

        outboxService.saveEvent(
                "Listing",
                updatedListing.getId(),
                "ListingUpdatedEvent",
                event
        );

        return this.mapper.toDto(updatedListing);
    }

    @Transactional
    public void deleteListing(UUID sellerId, Long id){
        Listing listing = this.listingRepository
                .findByIdAndSeller_Id(id, sellerId)
                .orElseThrow(() -> new ListingNotFoundException("Listing to delete not found."));

        this.listingRepository.deleteById(id);
        ListingDeletedEvent event = new ListingDeletedEvent(id);
        outboxService.saveEvent(
                "Listing",
                id,
                "ListingDeletedEvent",
                event
        );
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
