package com.wick66d.gamix_spring.store.product.dtos;

import com.wick66d.gamix_spring.global_enums.MarketType;

import java.util.List;

public record CreateProductDTO(
        String name, MarketType marketType, List<String> searchKeywords) {
}
                                                                                                                                                                                                                                                  