package com.wick66d.gamix_spring.search_service.searchPlatform;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;

import java.util.UUID;
@Entity
public class SearchPlatform {
    @Id
    private Long id;
    private String name;
    private Long productId;
}
