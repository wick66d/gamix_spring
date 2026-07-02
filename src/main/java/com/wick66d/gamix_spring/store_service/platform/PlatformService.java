package com.wick66d.gamix_spring.store_service.platform;

import com.wick66d.gamix_spring.events.*;
import com.wick66d.gamix_spring.exception.*;
import com.wick66d.gamix_spring.rabbitMQ.OutboxService;
import com.wick66d.gamix_spring.store_service.category.CategoryRepository;
import com.wick66d.gamix_spring.store_service.category.dtos.CategoryDTO;
import com.wick66d.gamix_spring.store_service.category.dtos.CreateCategoryDTO;
import com.wick66d.gamix_spring.store_service.category.entities.Category;
import com.wick66d.gamix_spring.store_service.listing.dtos.ListingDTO;
import com.wick66d.gamix_spring.store_service.listing.dtos.UpdateListingDTO;
import com.wick66d.gamix_spring.store_service.listing.entities.Listing;
import com.wick66d.gamix_spring.store_service.mapper.StoreEventMapper;
import com.wick66d.gamix_spring.store_service.mapper.StoreMapper;
import com.wick66d.gamix_spring.store_service.product.ProductRepository;
import com.wick66d.gamix_spring.store_service.product.entities.Product;
import com.wick66d.gamix_spring.store_service.region.Region;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

@Service
public class PlatformService {
    private final PlatformRepository platformRepository;
    private final ProductRepository productRepository;
    private final StoreEventMapper storeEventMapper;
    private final StoreMapper storeMapper;
    private final OutboxService outboxService;
    public PlatformService(ProductRepository productRepository, PlatformRepository platformRepository, StoreEventMapper storeEventMapper, StoreMapper storeMapper, OutboxService outboxService) {
        this.productRepository = productRepository;
        this.platformRepository = platformRepository;
        this.storeEventMapper = storeEventMapper;
        this.storeMapper = storeMapper;
        this.outboxService = outboxService;
    }
    @Transactional
    public PlatformDTO createPlatform(CreatePlatformDTO dto){
        Product product = productRepository.findById(dto.productId())
                .orElseThrow(() -> new ProductNotFoundException("Product not found"));
        Platform platform = new Platform(dto.name(), product);
        Platform savedPlatform = platformRepository.save(platform);

        PlatformCreatedEvent event = storeEventMapper.toPlatformCreatedEvent(savedPlatform);

        outboxService.saveEvent(
                "Platform",
                savedPlatform.getId(),
                "PlatformCreatedEvent",
                event
        );

        return storeMapper.toPlatformDTO(savedPlatform);
    }

    @Transactional
    public PlatformDTO updatePlatform(Long id, UpdatePlatformDTO dto){
        Platform platform = this.platformRepository
                .findById(id)
                .orElseThrow(() -> new PlatformNotSupportedException("Platform to update not found."));

        if(dto.name() != null && !dto.name().equals(platform.getName())){
            if(platformRepository.existsPlatformByName(dto.name())){
                throw new DuplicatePlatformException("Platform with the same title exists.");
            }
        }

        if(dto.productId() != null && !dto.productId().equals(platform.getProduct().getId())){
            Product product = this.productRepository.findById(dto.productId())
                    .orElseThrow(() -> new ProductNotFoundException("Specified product doesn't exist"));
            platform.setProduct(product);
        }

        this.storeMapper.updatePlatform(dto, platform);
        Platform updatedPlatform = platformRepository.save(platform);
        PlatformUpdatedEvent event = this.storeEventMapper.toPlatformUpdatedEvent(updatedPlatform);

        outboxService.saveEvent(
                "Platform",
                updatedPlatform.getId(),
                "PlatformUpdatedEvent",
                event
        );

        return this.storeMapper.toPlatformDTO(updatedPlatform);
    }

    @Transactional
    public void deletePlatform(Long id){
        Platform platform = this.platformRepository
                .findById(id)
                .orElseThrow(() -> new PlatformNotSupportedException("Platform with the specified id was not found."));
        this.platformRepository.deleteById(id);
        PlatformDeletedEvent event = new PlatformDeletedEvent(id);
        outboxService.saveEvent(
                "Platform",
                id,
                "PlatformDeletedEvent",
                event
        );
    }
}
