package com.wick66d.gamix_spring.store.seed;

import com.wick66d.gamix_spring.store.category.entities.Category;
import com.wick66d.gamix_spring.store.platform.Platform;
import com.wick66d.gamix_spring.store.product.entities.Product;
import com.wick66d.gamix_spring.store.region.Region;

import java.util.List;

public record SeededProduct(Product product, List<Category> categories,
                            List<Platform> platforms, List<Region> regions) {
}
