package com.wick66d.gamix_spring.store;

import java.util.List;

public record ProductUpdatedEvent(Long id, String name, MarketType marketType, List<String> keywords) {
}
