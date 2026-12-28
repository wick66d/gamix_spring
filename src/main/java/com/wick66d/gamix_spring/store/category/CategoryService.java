package com.wick66d.gamix_spring.store.category;

import com.wick66d.gamix_spring.exception.CategoryMismatchException;
import com.wick66d.gamix_spring.exception.CategoryNotSupportedException;
import com.wick66d.gamix_spring.exception.DuplicateCategoryException;
import com.wick66d.gamix_spring.exception.ProductNotFoundException;
import com.wick66d.gamix_spring.store.category.dtos.CategoryDTO;
import com.wick66d.gamix_spring.store.category.dtos.CreateCategoryDTO;
import com.wick66d.gamix_spring.store.category.dtos.UpdateCategoryDTO;
import com.wick66d.gamix_spring.store.category.entities.Category;
import com.wick66d.gamix_spring.store.events.CategoryCreatedEvent;
import com.wick66d.gamix_spring.store.events.CategoryDeletedEvent;
import com.wick66d.gamix_spring.store.events.CategoryUpdatedEvent;
import com.wick66d.gamix_spring.store.mapper.StoreEventMapper;
import com.wick66d.gamix_spring.store.mapper.StoreMapper;
import com.wick66d.gamix_spring.store.product.ProductRepository;
import com.wick66d.gamix_spring.store.product.entities.Product;
import jakarta.transaction.Transactional;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;


@Service
public class CategoryService {
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final StoreEventMapper storeEventMapper;
    private final StoreMapper storeMapper;
    private final ApplicationEventPublisher events;

    public CategoryService(ProductRepository productRepository, CategoryRepository categoryRepository, StoreEventMapper storeEventMapper, StoreMapper storeMapper, ApplicationEventPublisher events) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.storeEventMapper = storeEventMapper;
        this.storeMapper = storeMapper;
        this.events = events;
    }

    @Transactional
    public CategoryDTO createCategory(CreateCategoryDTO dto) {
        Product product = productRepository.findById(dto.productId())
                .orElseThrow(() -> new ProductNotFoundException("Product not found"));

        if (categoryRepository.existsByNameAndProduct_Id(dto.name(), product.getId())) {
            throw new DuplicateCategoryException("A category with the same name already exists for this product");
        }

        Category category = product.addCategory(dto.name(), dto.type());
        Category saved = categoryRepository.saveAndFlush(category);

        CategoryCreatedEvent event = storeEventMapper.toCategoryCreatedEvent(saved);

        events.publishEvent(event);

        return storeMapper.toCategoryDTO(saved);
    }

    @Transactional
    public CategoryDTO updateCategory(Long id, UpdateCategoryDTO dto) {
        Category category = this.categoryRepository
                .findById(id)
                .orElseThrow(() -> new CategoryNotSupportedException("Category to update not found."));

        if (dto.name() != null && !dto.name().equals(category.getName()) &&
                categoryRepository.existsByNameAndProduct_IdAndIdNot(dto.name(),
                        category.getProduct().getId(), id)) {
            throw new DuplicateCategoryException("Category with the same name exists.");
        }

        this.storeMapper.updateCategory(dto, category);
        Category updatedCategory = categoryRepository.save(category);
        CategoryUpdatedEvent event = this.storeEventMapper.toCategoryUpdatedEvent(updatedCategory);
        //built before the event: the search listener clears the persistence context, after that product can't load
        CategoryDTO response = this.storeMapper.toCategoryDTO(updatedCategory);

        events.publishEvent(event);

        return response;
    }

    @Transactional
    public void deleteCategory(Long id) {
        Category category = categoryRepository.findById(id).orElseThrow(() ->
                new CategoryMismatchException("Category with the specified id was not found"));

        Long productId = category.getProduct().getId();

        categoryRepository.delete(category);

        events.publishEvent(new CategoryDeletedEvent(category.getId(), productId));
    }
}
