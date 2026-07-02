package com.wick66d.gamix_spring.store_service.region;

import com.wick66d.gamix_spring.events.*;
import com.wick66d.gamix_spring.exception.*;
import com.wick66d.gamix_spring.rabbitMQ.OutboxService;
import com.wick66d.gamix_spring.store_service.mapper.StoreEventMapper;
import com.wick66d.gamix_spring.store_service.mapper.StoreMapper;
import com.wick66d.gamix_spring.store_service.platform.Platform;
import com.wick66d.gamix_spring.store_service.platform.PlatformDTO;
import com.wick66d.gamix_spring.store_service.platform.UpdatePlatformDTO;
import com.wick66d.gamix_spring.store_service.product.ProductRepository;
import com.wick66d.gamix_spring.store_service.product.entities.Product;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

@Service
public class RegionService {
    private final RegionRepository regionRepository;
    private final ProductRepository productRepository;
    private final StoreEventMapper storeEventMapper;
    private final StoreMapper storeMapper;
    private final OutboxService outboxService;
    public RegionService(ProductRepository productRepository, RegionRepository regionRepository,
                           StoreEventMapper storeEventMapper, StoreMapper storeMapper,
                           OutboxService outboxService) {
        this.productRepository = productRepository;
        this.regionRepository = regionRepository;
        this.storeEventMapper = storeEventMapper;
        this.storeMapper = storeMapper;
        this.outboxService = outboxService;
    }
    @Transactional
    public RegionDTO createRegion(CreateRegionDTO dto){
        Product product = productRepository.findById(dto.productId())
                .orElseThrow(() -> new ProductNotFoundException("Product not found"));
        Region region = new Region(dto.name(), product);
        Region savedRegion = regionRepository.save(region);

        RegionCreatedEvent event = storeEventMapper.toRegionCreatedEvent(savedRegion);

        outboxService.saveEvent(
                "Region",
                savedRegion.getId(),
                "RegionCreatedEvent",
                event
        );

        return storeMapper.toRegionDTO(savedRegion);
    }

    @Transactional
    public RegionDTO updateRegion(Long id, UpdateRegionDTO dto){
        Region region = this.regionRepository
                .findById(id)
                .orElseThrow(() -> new RegionNotSupportedException("Region to update not found."));

        if(dto.name() != null && !dto.name().equals(region.getName())){
            if(regionRepository.existsRegionByName(dto.name())){
                throw new DuplicateRegionException("Region with the same title exists.");
            }
        }

        if(dto.productId() != null && !dto.productId().equals(region.getProduct().getId())){
            Product product = this.productRepository.findById(dto.productId())
                    .orElseThrow(() -> new ProductNotFoundException("Specified product doesn't exist"));
            region.setProduct(product);
        }

        this.storeMapper.updateRegion(dto, region);
        Region updatedRegion = regionRepository.save(region);
        RegionUpdatedEvent event = this.storeEventMapper.toRegionUpdatedEvent(updatedRegion);

        outboxService.saveEvent(
                "Region",
                updatedRegion.getId(),
                "RegionUpdatedEvent",
                event
        );

        return this.storeMapper.toRegionDTO(updatedRegion);
    }

    @Transactional
    public void deleteRegion(Long id){
        Region region = this.regionRepository
                .findById(id)
                .orElseThrow(() -> new RegionNotSupportedException("Region with the specified id was not found."));
        this.regionRepository.deleteById(id);
        RegionDeletedEvent event = new RegionDeletedEvent(id);
        outboxService.saveEvent(
                "Region",
                id,
                "RegionDeletedEvent",
                event
        );
    }
}
