package com.wick66d.gamix_spring.identity;

import com.wick66d.gamix_spring.identity.entities.User;

import java.util.Optional;
import java.util.UUID;

public interface UserDirectory {
    Optional<User> findById(UUID userId);

    User referenceTo(UUID userId);

    User register(UUID userId, String email, String username);
}
