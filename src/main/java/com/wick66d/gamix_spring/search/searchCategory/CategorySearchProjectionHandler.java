package com.wick66d.gamix_spring.search.searchCategory;

import com.wick66d.gamix_spring.exception.ProductNotFoundException;
import com.wick66d.gamix_spring.search.mappers.SearchEventMapper;
import com.wick66d.gamix_spring.search.searchProduct.entity.SearchProduct;
import com.wick66d.gamix_spring.search.searchProduct.repository.SearchProductRepository;
import com.wick66d.gamix_spring.store.events.CategoryCreatedEvent;
import com.wick66d.gamix_spring.store.events.CategoryDeletedEvent;
import com.wick66d.gamix_spring.store.events.CategoryUpdatedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Component
public class CategorySearchProjectionHandler {
    private final SearchProductRepository searchProductRepository;
    private final SearchEventMapper eventMapper;

    public CategorySearchProjectionHandler(SearchProductRepository searchProductRepository, SearchEventMapper eventMapper) {
        this.searchProductRepository = searchProductRepository;
        this.eventMapper = eventMapper;
    }

    @EventListener
    @Transactional
    public void on(CategoryCreatedEvent event) {
        SearchProduct product = searchProductRepository.findByIdForUpdate(event.productId())
                .orElseThrow(() -> new ProductNotFoundException("Specified product not found"));

        List<SearchCategory> categories = copyCategories(product);

        replaceOrAdd(categories, eventMapper.toSearchCategory(event));

        product.setCategories(categories);
        searchProductRepository.save(product);
    }

    @EventListener
    @Transactional
    public void on(CategoryUpdatedEvent event) {
        SearchProduct product = findSearchProduct(event.productId());

        List<SearchCategory> categories = copyCategories(product);

        replaceOrAdd(categories, eventMapper.toSearchCategory(event));

        product.setCategories(categories);
        searchProductRepository.save(product);
    }

    @EventListener
    @Transactional
    public void on(CategoryDeletedEvent event) {
        SearchProduct product = findSearchProduct(event.productId());

        List<SearchCategory> categories = copyCategories(product);

        categories.removeIf(category -> Objects.equals(category.getId(), event.id()));

        product.setCategories(categories);
        searchProductRepository.save(product);
    }

    private SearchProduct findSearchProduct(Long productId) {
        return searchProductRepository.findByIdForUpdate(productId).orElseThrow(() ->
                new ProductNotFoundException("Search product projection not found : " + productId));
    }

    private List<SearchCategory> copyCategories(SearchProduct product) {
        if (product.getCategories() == null) {
            return new ArrayList<>();
        }

        return new ArrayList<>(product.getCategories());
    }

    private void replaceOrAdd(
            List<SearchCategory> categories,
            SearchCategory replacement
    ) {
        for (int i = 0; i < categories.size(); i++) {
            if (Objects.equals(categories.get(i).getId(), replacement.getId())) {
                categories.set(i, replacement);
                return;
            }
        }

        categories.add(replacement);
    }

}
