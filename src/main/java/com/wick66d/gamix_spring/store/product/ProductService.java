package com.wick66d.gamix_spring.store.product;

import com.wick66d.gamix_spring.exception.DuplicateProductException;
import com.wick66d.gamix_spring.exception.InvalidListingDetailsException;
import com.wick66d.gamix_spring.exception.ProductNotFoundException;
import com.wick66d.gamix_spring.store.events.ProductCreatedEvent;
import com.wick66d.gamix_spring.store.events.ProductDeletedEvent;
import com.wick66d.gamix_spring.store.mapper.StoreEventMapper;
import com.wick66d.gamix_spring.store.mapper.StoreMapper;
import com.wick66d.gamix_spring.store.product.dtos.CreateProductDTO;
import com.wick66d.gamix_spring.store.product.dtos.ProductDTO;
import com.wick66d.gamix_spring.store.product.dtos.UpdateProductDTO;
import com.wick66d.gamix_spring.store.product.entities.Product;
import jakarta.transaction.Transactional;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

@Service
public class ProductService {
    private final ProductRepository productRepository;
    private final StoreEventMapper storeEventMapper;
    private final StoreMapper storeMapper;
    private final ApplicationEventPublisher events;

    public ProductService(ProductRepository productRepository, StoreEventMapper storeEventMapper, StoreMapper storeMapper, ApplicationEventPublisher events) {
        this.productRepository = productRepository;
        this.storeEventMapper = storeEventMapper;
        this.storeMapper = storeMapper;
        this.events = events;
    }

    @Transactional
    public ProductDTO createProduct(CreateProductDTO dto) {
        if (dto.name() == null || dto.name().isBlank()) {
            throw new InvalidListingDetailsException("Product name must not be blank");
        }
        if (productRepository.existsByNameIgnoreCase(dto.name())) {
            throw new DuplicateProductException("A product with this name already exists");
        }

        Product product = new Product(dto.name(), dto.marketType(), dto.searchKeywords());

        Product savedProduct = productRepository.save(product);

        ProductCreatedEvent event = storeEventMapper.toProductCreatedEvent(savedProduct);

        events.publishEvent(event);

        return storeMapper.toProductDTO(savedProduct);
    }

    @Transactional
    public ProductDTO updateProduct(Long productId, UpdateProductDTO dto) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ProductNotFoundException("Specified product was not found"));

        boolean nameChanged = dto.name() != null && !dto.name().equals(product.getName());

        if (nameChanged && productRepository.existsByNameIgnoreCaseAndIdNot(dto.name(), productId)) {
            throw new DuplicateProductException("A product with this name already exists");
        }

        boolean changed = product.updateDetails(dto.name(), dto.searchKeywords());

        ProductDTO response = storeMapper.toProductDTO(product);

        if (changed) {
            productRepository.flush();

            events.publishEvent(storeEventMapper.toProductUpdatedEvent(product));
        }

        return response;
    }

    @Transactional
    public void deleteProduct(Long id) {
        if (this.productRepository.findById(id).isEmpty()) {
            throw new ProductNotFoundException("Product with the specified id was not found.");
        }
        
        this.productRepository.deleteById(id);
        ProductDeletedEvent event = new ProductDeletedEvent(id);

        events.publishEvent(event);
    }
}
