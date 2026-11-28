package com.wick66d.gamix_spring.store;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@ConfigurationProperties("gamix.store.minimum-price-property")
public record MinimumPriceProperties(Map<CategoryType, BigDecimal> minimumPrices) {
    public MinimumPriceProperties {
        if (minimumPrices == null) {
            throw new IllegalStateException("No minimum prices found");
        }
        List<CategoryType> missing = new ArrayList<>();
        for (CategoryType categoryType : CategoryType.values()) {
            if (!minimumPrices.containsKey(categoryType)) {
                missing.add(categoryType);
            }
        }

        if (!missing.isEmpty()) {
            throw new IllegalStateException("Missing fee sellerRates for : " + missing);
        }
    }
}
