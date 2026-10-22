package com.wick66d.gamix_spring.store.events;

import com.wick66d.gamix_spring.store.MarketType;

import java.util.List;

public record ProductUpdatedEvent(Long id, String name, MarketType marketType, List<String> keywords) {
}
