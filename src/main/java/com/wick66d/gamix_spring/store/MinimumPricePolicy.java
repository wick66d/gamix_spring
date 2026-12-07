package com.wick66d.gamix_spring.store;

import java.math.BigDecimal;

public interface MinimumPricePolicy {
    BigDecimal getMinimumPrice(CategoryType categoryType);
}
