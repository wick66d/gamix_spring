package com.wick66d.gamix_spring.search_service.searchPlatform;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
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
