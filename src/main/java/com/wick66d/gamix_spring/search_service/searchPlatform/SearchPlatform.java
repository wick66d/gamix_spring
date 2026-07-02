package com.wick66d.gamix_spring.search_service.searchPlatform;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;
@Entity
@Getter
@Setter
@NoArgsConstructor
public class SearchPlatform {
    @Id
    private Long id;
    private String name;
    private Long productId;
    private String productName;
}
