package com.wick66d.gamix_spring.identity_service.entities;

import com.wick66d.gamix_spring.global_enums.Role;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Getter
@Setter
@Table(name = "users")
public class User {
    @Id
    private UUID id;
    @Column(nullable = false, unique = true)
    private String username;

    @Column(nullable = false, unique = true)
    private String email;
    @Column(nullable = false)
    private String passwordHash;
    @Enumerated(EnumType.STRING)
    private Role role;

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
