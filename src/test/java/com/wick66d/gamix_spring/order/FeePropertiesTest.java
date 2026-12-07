package com.wick66d.gamix_spring.order;

import com.wick66d.gamix_spring.store.CategoryType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

import static com.wick66d.gamix_spring.order.OrderFixtures.getCategoryTypeFeeRateMap;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class FeePropertiesTest {
    @Test
    public void missingCategoryTypeThrows() {
        Map<CategoryType, FeeRate> commission = new HashMap<>();
        commission.put(CategoryType.ACCOUNT, new FeeRate(BigDecimal.valueOf(0.02), BigDecimal.valueOf(2)));
        commission.put(CategoryType.CURRENCY, new FeeRate(BigDecimal.valueOf(0.02), BigDecimal.valueOf(2)));
        commission.put(CategoryType.SERVICE, new FeeRate(BigDecimal.valueOf(0.02), BigDecimal.valueOf(2)));
        commission.put(CategoryType.COURSES, new FeeRate(BigDecimal.valueOf(0.02), BigDecimal.valueOf(2)));
        commission.put(CategoryType.GAMES, new FeeRate(BigDecimal.valueOf(0.02), BigDecimal.valueOf(2)));
        commission.put(CategoryType.GIFTCARDS, new FeeRate(BigDecimal.valueOf(0.02), BigDecimal.valueOf(2)));
        commission.put(CategoryType.ITEMS, new FeeRate(BigDecimal.valueOf(0.02), BigDecimal.valueOf(2)));
        commission.put(CategoryType.SOFTWARE, new FeeRate(BigDecimal.valueOf(0.02), BigDecimal.valueOf(2)));
        commission.put(CategoryType.TOPUPS, new FeeRate(BigDecimal.valueOf(0.02), BigDecimal.valueOf(2)));
//        commission.put(CategoryType.SUBSCRIPTIONS, new FeeRate(BigDecimal.valueOf(0.02), BigDecimal.valueOf(2)));

        var result = assertThrows(IllegalStateException.class, () -> new FeeProperties(commission, new FeeRate(BigDecimal.valueOf(0.03), BigDecimal.valueOf(0.10))));

    }

    @Test
    public void noMissingCategoryTypes() {
        Map<CategoryType, FeeRate> commission = getCategoryTypeFeeRateMap();

        assertDoesNotThrow(() -> new FeeProperties(commission, new FeeRate(BigDecimal.valueOf(0.03), BigDecimal.valueOf(0.10))));
    }


}
