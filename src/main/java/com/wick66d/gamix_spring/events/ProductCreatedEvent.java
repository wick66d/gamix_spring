package com.wick66d.gamix_spring.events;

import com.wick66d.gamix_spring.global_enums.MarketType;
import com.wick66d.gamix_spring.store.category.entities.Category;

import java.util.List;

public record ProductCreatedEvent(Long id, String title, MarketType marketType, List<String> keywords, List<Category> categories) {
}
