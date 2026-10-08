package com.wick66d.gamix_spring.identity.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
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

    private Instant createdAt;

    public User(UUID id, String email, String username) {
        this.id = id;
        this.email = email;
        this.username = username;
        createdAt = Instant.now();
    }

    public User() {

    }

}
