package com.wick66d.gamix_spring.store.platform;

import com.wick66d.gamix_spring.exception.DuplicatePlatformException;
import com.wick66d.gamix_spring.exception.PlatformNotSupportedException;
import com.wick66d.gamix_spring.exception.ProductNotFoundException;
import com.wick66d.gamix_spring.store.events.PlatformCreatedEvent;
import com.wick66d.gamix_spring.store.events.PlatformDeletedEvent;
import com.wick66d.gamix_spring.store.events.PlatformUpdatedEvent;
import com.wick66d.gamix_spring.store.mapper.StoreEventMapper;
import com.wick66d.gamix_spring.store.mapper.StoreMapper;
import com.wick66d.gamix_spring.store.product.ProductRepository;
import com.wick66d.gamix_spring.store.product.entities.Product;
import jakarta.transaction.Transactional;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

@Service
public class PlatformService {
    private final PlatformRepository platformRepository;
    private final ProductRepository productRepository;
    private final StoreEventMapper storeEventMapper;
    private final StoreMapper storeMapper;
    private final ApplicationEventPublisher events;

    public PlatformService(ProductRepository productRepository, PlatformRepository platformRepository, StoreEventMapper storeEventMapper, StoreMapper storeMapper, ApplicationEventPublisher events) {
        this.productRepository = productRepository;
        this.platformRepository = platformRepository;
        this.storeEventMapper = storeEventMapper;
        this.storeMapper = storeMapper;
        this.events = events;
    }

    @Transactional
    public PlatformDTO createPlatform(CreatePlatformDTO dto) {
        Product product = productRepository.findById(dto.productId())
                .orElseThrow(() -> new ProductNotFoundException("Product not found"));

        if (platformRepository.existsByNameAndProduct_Id(dto.name(), product.getId())) {
            throw new DuplicatePlatformException("A platform with the same name already exists for this product");
        }

        Platform platform = new Platform(dto.name(), product);
        Platform savedPlatform = platformRepository.save(platform);

        PlatformCreatedEvent event = storeEventMapper.toPlatformCreatedEvent(savedPlatform);

        events.publishEvent(event);

        return storeMapper.toPlatformDTO(savedPlatform);
    }

    @Transactional
    public PlatformDTO updatePlatform(Long id, UpdatePlatformDTO dto) {
        Platform platform = this.platformRepository
                .findById(id)
                .orElseThrow(() -> new PlatformNotSupportedException("Platform to update not found."));

        if (dto.name() != null && !dto.name().equals(platform.getName()) &&
                platformRepository.existsByNameAndProduct_IdAndIdNot(dto.name(),
                        platform.getProduct().getId(), id)) {
            throw new DuplicatePlatformException("Platform with the same name exists.");
        }

        this.storeMapper.updatePlatform(dto, platform);
        Platform updatedPlatform = platformRepository.save(platform);
        PlatformUpdatedEvent event = this.storeEventMapper.toPlatformUpdatedEvent(updatedPlatform);
        //built before the event: the search listener clears the persistence context, after that product can't load
        PlatformDTO response = this.storeMapper.toPlatformDTO(updatedPlatform);

        events.publishEvent(event);

        return response;
    }

    @Transactional
    public void deletePlatform(Long id) {
        Platform platform = this.platformRepository
                .findById(id)
                .orElseThrow(() -> new PlatformNotSupportedException("Platform with the specified id was not found."));
        this.platformRepository.deleteById(id);
        PlatformDeletedEvent event = new PlatformDeletedEvent(id);

        events.publishEvent(event);
    }
}
