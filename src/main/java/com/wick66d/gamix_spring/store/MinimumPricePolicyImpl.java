package com.wick66d.gamix_spring.store;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class MinimumPricePolicyImpl implements MinimumPricePolicy {
    private final MinimumPriceProperties minimumPriceProperties;

    public MinimumPricePolicyImpl(MinimumPriceProperties minimumPriceProperties) {
        this.minimumPriceProperties = minimumPriceProperties;
    }

    @Override
    public BigDecimal getMinimumPrice(CategoryType categoryType) {
        return minimumPriceProperties.minimumPrices().get(categoryType);
    }
}
