package com.wick66d.gamix_spring.store_service.category;
import com.wick66d.gamix_spring.events.CategoryCreatedEvent;
import com.wick66d.gamix_spring.events.CategoryDeletedEvent;
import com.wick66d.gamix_spring.exception.CategoryMismatchException;
import com.wick66d.gamix_spring.exception.ProductNotFoundException;
import com.wick66d.gamix_spring.rabbitMQ.OutboxService;
import com.wick66d.gamix_spring.store_service.category.dtos.CategoryDTO;
import com.wick66d.gamix_spring.store_service.category.dtos.CreateCategoryDTO;
import com.wick66d.gamix_spring.store_service.category.entities.Category;
import com.wick66d.gamix_spring.store_service.mapper.StoreEventMapper;
import com.wick66d.gamix_spring.store_service.mapper.StoreMapper;
import com.wick66d.gamix_spring.store_service.product.ProductRepository;
import com.wick66d.gamix_spring.store_service.product.entities.Product;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;


@Service
public class CategoryService {
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final StoreEventMapper storeEventMapper;
    private final StoreMapper storeMapper;
    private final OutboxService outboxService;
    public CategoryService(ProductRepository productRepository, CategoryRepository categoryRepository, StoreEventMapper storeEventMapper, StoreMapper storeMapper, OutboxService outboxService) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.storeEventMapper = storeEventMapper;
        this.storeMapper = storeMapper;
        this.outboxService = outboxService;
    }

    @Transactional
    public CategoryDTO createCategory(CreateCategoryDTO dto){
        Product product = productRepository.findById(dto.productId())
                .orElseThrow(() -> new ProductNotFoundException("Product not found"));
        Category category = new Category(dto.name(), dto.type(), product);
        Category savedCategory = categoryRepository.save(category);

        CategoryCreatedEvent event = storeEventMapper.toCategoryCreatedEvent(savedCategory);

        outboxService.saveEvent(
                "Category",
                savedCategory.getId(),
                "CategoryCreatedEvent",
                event
        );

        return storeMapper.toCategoryDTO(savedCategory);
    }

    @Transactional
    public void deleteCategory(Long id){
        Category category = this.categoryRepository
                .findById(id)
                .orElseThrow(() -> new CategoryMismatchException("Category with the specified id was not found."));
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
