package com.wick66d.gamix_spring.search_service.searchProduct.entity;

import com.wick66d.gamix_spring.global_enums.MarketType;
import com.wick66d.gamix_spring.search_service.searchProduct.searchCategory.SearchCategory;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.List;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SearchProduct {
    @Id
    private Long id;
    private String name;
    @Enumerated(EnumType.STRING)
    private MarketType marketType;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private List<String> keywords;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private List<SearchCategory> categories;
}

