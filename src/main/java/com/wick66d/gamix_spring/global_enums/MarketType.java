package com.wick66d.gamix_spring.global_enums;

import java.util.List;

public enum MarketType {

    INGAME(
            List.of(
                    CategoryType.ACCOUNT,
                    CategoryType.CURRENCY,
                    CategoryType.ITEMS,
                    CategoryType.SERVICE
            )
    ),

    DIGITAL(
            List.of(
                    CategoryType.GAMES,
                    CategoryType.SOFTWARE,
                    CategoryType.GIFTCARDS,
                    CategoryType.COURSES,
                    CategoryType.SUBSCRIPTIONS
            )
    );

    private final List<CategoryType>
            allowedCategories;

    MarketType(
            List<CategoryType>
                    allowedCategories
    ) {
        this.allowedCategories =
                allowedCategories;
    }

    public List<CategoryType>
    getAllowedCategories() {
        return allowedCategories;
    }
}
