package com.wick66d.gamix_spring.store.product;

import com.wick66d.gamix_spring.events.CategoryDeletedEvent;
import com.wick66d.gamix_spring.events.ProductCreatedEvent;
import com.wick66d.gamix_spring.exception.CategoryMismatchException;
import com.wick66d.gamix_spring.rabbitMQ.OutboxService;
import com.wick66d.gamix_spring.store.category.CategoryRepository;
import com.wick66d.gamix_spring.store.mapper.StoreEventMapper;
import com.wick66d.gamix_spring.store.mapper.StoreMapper;
import com.wick66d.gamix_spring.store.product.dtos.CreateProductDTO;
import com.wick66d.gamix_spring.store.product.dtos.ProductDTO;
import com.wick66d.gamix_spring.store.product.entities.Product;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

@Service
public class ProductService {
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final StoreEventMapper storeEventMapper;
    private final StoreMapper storeMapper;
    private final OutboxService outboxService;
    public ProductService(ProductRepository productRepository, CategoryRepository categoryRepository, StoreEventMapper storeEventMapper, StoreMapper storeMapper, OutboxService outboxService) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.storeEventMapper = storeEventMapper;
        this.storeMapper = storeMapper;
        this.outboxService = outboxService;
    }

    @Transactional
    public ProductDTO createProduct(CreateProductDTO dto){
        Product product = new Product(dto.title(), dto.marketType(), dto.searchKeywords(), dto.availableCategories());
        Product savedProduct = productRepository.save(product);

        ProductCreatedEvent event = storeEventMapper.toProductCreatedEvent(savedProduct);

        outboxService.saveEvent(
                "Product",
                savedProduct.getId(),
                "ProductCreatedEvent",
                event
        );

        return storeMapper.toProductDTO(savedProduct);
    }

    @Transactional
    public void deleteProduct(Long id){
        if(this.categoryRepository.findById(id).isEmpty()){
            throw new CategoryMismatchException("Category with the specified id was not found.");
        }
        this.categoryRepository.deleteById(id);
        CategoryDeletedEvent event = new CategoryDeletedEvent(id);
        outboxService.saveEvent(
                "Category",
                id,
                "CategoryDeletedEvent",
                event
        );
    }
}
