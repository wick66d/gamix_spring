package com.wick66d.gamix_spring.store.region;

import com.wick66d.gamix_spring.exception.DuplicateRegionException;
import com.wick66d.gamix_spring.exception.ProductNotFoundException;
import com.wick66d.gamix_spring.exception.RegionNotSupportedException;
import com.wick66d.gamix_spring.store.events.RegionCreatedEvent;
import com.wick66d.gamix_spring.store.events.RegionDeletedEvent;
import com.wick66d.gamix_spring.store.events.RegionUpdatedEvent;
import com.wick66d.gamix_spring.store.mapper.StoreEventMapper;
import com.wick66d.gamix_spring.store.mapper.StoreMapper;
import com.wick66d.gamix_spring.store.product.ProductRepository;
import com.wick66d.gamix_spring.store.product.entities.Product;
import jakarta.transaction.Transactional;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

@Service
public class RegionService {
    private final RegionRepository regionRepository;
    private final ProductRepository productRepository;
    private final StoreEventMapper storeEventMapper;
    private final StoreMapper storeMapper;
    private final ApplicationEventPublisher events;

    public RegionService(ProductRepository productRepository, RegionRepository regionRepository,
                         StoreEventMapper storeEventMapper, StoreMapper storeMapper, ApplicationEventPublisher events
    ) {
        this.productRepository = productRepository;
        this.regionRepository = regionRepository;
        this.storeEventMapper = storeEventMapper;
        this.storeMapper = storeMapper;
        this.events = events;
    }

    @Transactional
    public RegionDTO createRegion(CreateRegionDTO dto) {
        Product product = productRepository.findById(dto.productId())
                .orElseThrow(() -> new ProductNotFoundException("Product not found"));

        if (regionRepository.existsByNameAndProduct_Id(dto.name(), product.getId())) {
            throw new DuplicateRegionException("A region with the same name already exists for this product");
        }

        Region region = new Region(dto.name(), product);
        Region savedRegion = regionRepository.save(region);

        RegionCreatedEvent event = storeEventMapper.toRegionCreatedEvent(savedRegion);

        events.publishEvent(event);

        return storeMapper.toRegionDTO(savedRegion);
    }

    @Transactional
    public RegionDTO updateRegion(Long id, UpdateRegionDTO dto) {
        Region region = this.regionRepository
                .findById(id)
                .orElseThrow(() -> new RegionNotSupportedException("Region to update not found."));

        if (dto.name() != null && !dto.name().equals(region.getName()) &&
                regionRepository.existsByNameAndProduct_IdAndIdNot(dto.name(),
                        region.getProduct().getId(), id)) {
            throw new DuplicateRegionException("Region with the same name exists.");
        }

        this.storeMapper.updateRegion(dto, region);
        Region updatedRegion = regionRepository.save(region);
        RegionUpdatedEvent event = this.storeEventMapper.toRegionUpdatedEvent(updatedRegion);
        //built before the event: the search listener clears the persistence context, after that product can't load
        RegionDTO response = this.storeMapper.toRegionDTO(updatedRegion);

        events.publishEvent(event);

        return response;
    }

    @Transactional
    public void deleteRegion(Long id) {
        Region region = this.regionRepository
                .findById(id)
                .orElseThrow(() -> new RegionNotSupportedException("Region with the specified id was not found."));
        this.regionRepository.deleteById(id);
        RegionDeletedEvent event = new RegionDeletedEvent(id);

        events.publishEvent(event);
    }
}
