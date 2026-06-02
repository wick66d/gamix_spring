package com.wick66d.gamix_spring.search_service.searchRegion;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;

import java.util.UUID;
@Entity
public class SearchRegion {
    @Id
    private Long id;
    private String name;
    private Long productId;
}
