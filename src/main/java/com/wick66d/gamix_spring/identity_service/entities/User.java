package com.wick66d.gamix_spring.identity_service.entities;

import com.wick66d.gamix_spring.global_enums.Role;
import com.wick66d.gamix_spring.store_service.listing.entities.Listing;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
@Getter
@Setter
@Entity
@Table(name = "users")
public class User {
    @Id
    private UUID id;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false, unique = true)
    private String username;

    @Column(nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    private Role role;

    @OneToMany(mappedBy = "seller")
    private List<Listing> listings;

    private Instant createdAt;

    public User(UUID id, String email, String username, String passwordHash) {
        this.id = id;
        this.email = email;
        this.username = username;
        role = Role.CUSTOMER;
        createdAt = Instant.now();
        this.passwordHash = passwordHash;
    }

    public User() {

    }
}
