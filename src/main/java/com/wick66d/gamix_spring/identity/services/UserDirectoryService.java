package com.wick66d.gamix_spring.identity.services;

import com.wick66d.gamix_spring.identity.UserDirectory;
import com.wick66d.gamix_spring.identity.entities.User;
import com.wick66d.gamix_spring.identity.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Service
class UserDirectoryService implements UserDirectory {
    private final UserRepository userRepository;

    UserDirectoryService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public Optional<User> findById(UUID userId) {
        return userRepository.findById(userId);
    }

    @Override
    public User referenceTo(UUID userId) {
        return userRepository.getReferenceById(userId);
    }

    @Override
    @Transactional
    public User register(UUID userId, String email, String username) {
        if (userRepository.existsById(userId)) {
            throw new IllegalStateException("User " + userId + " already exists");
        }
        return userRepository.save(new User(userId, email, username));
    }
}
