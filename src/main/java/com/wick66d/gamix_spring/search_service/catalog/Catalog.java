package com.wick66d.gamix_spring.search_service.catalog;

import com.wick66d.gamix_spring.global_enums.MarketType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.List;
import java.util.UUID;
@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Catalog {
    @Id

    private Long id;

    @Column(unique = true)
    private Long productId;

    private String productName;

    @Enumerated(EnumType.STRING)
    private MarketType marketType;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private List<Category> categories;
}

