package com.wick66d.gamix_spring.events;

import com.wick66d.gamix_spring.global_enums.MarketType;

import java.util.List;

public record ProductCreatedEvent(Long id, String name, MarketType marketType, List<String> keywords) {
}
