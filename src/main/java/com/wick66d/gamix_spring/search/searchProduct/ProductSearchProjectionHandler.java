package com.wick66d.gamix_spring.search.searchProduct;

import com.wick66d.gamix_spring.search.mappers.SearchEventMapper;
import com.wick66d.gamix_spring.search.searchProduct.entity.SearchProduct;
import com.wick66d.gamix_spring.search.searchProduct.repository.SearchProductRepository;
import com.wick66d.gamix_spring.store.events.ProductCreatedEvent;
import com.wick66d.gamix_spring.store.events.ProductDeletedEvent;
import com.wick66d.gamix_spring.store.events.ProductUpdatedEvent;
import jakarta.transaction.Transactional;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class ProductSearchProjectionHandler {
    private final SearchProductRepository repository;
    private final SearchEventMapper searchEventMapper;

    ProductSearchProjectionHandler(SearchProductRepository repository, SearchEventMapper searchEventMapper) {
        this.repository = repository;
        this.searchEventMapper = searchEventMapper;
    }

    @EventListener
    @Transactional
    public void on(ProductCreatedEvent event) {
        SearchProduct product = searchEventMapper.toSearchProduct(event);
        repository.save(product);
    }

    @EventListener
    @Transactional
    public void on(ProductUpdatedEvent event) {
        SearchProduct searchProduct = repository.findById(event.id()).orElseThrow(() ->
                new IllegalStateException("Search product projection not found : " + event.id()));

        searchEventMapper.updateSearchProduct(event, searchProduct);

        repository.save(searchProduct);
    }

    @EventListener
    @Transactional
    public void on(ProductDeletedEvent event) {
        repository.deleteById(event.id());
    }
}