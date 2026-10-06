package com.wick66d.gamix_spring.global_enums;

import lombok.Getter;

import java.util.Set;

@Getter
public enum MarketType {

    INGAME(
            Set.of(
                    CategoryType.ACCOUNT,
                    CategoryType.CURRENCY,
                    CategoryType.ITEMS,
                    CategoryType.SERVICE,
                    CategoryType.TOPUPS
            )
    ),

    DIGITAL(
            Set.of(
                    CategoryType.GAMES,
                    CategoryType.SOFTWARE,
                    CategoryType.GIFTCARDS,
                    CategoryType.COURSES,
                    CategoryType.SUBSCRIPTIONS
            )
    );

    private final Set<CategoryType>
            allowedCategories;

    MarketType(
            Set<CategoryType>
                    allowedCategories
    ) {
        this.allowedCategories =
                allowedCategories;
    }

}
