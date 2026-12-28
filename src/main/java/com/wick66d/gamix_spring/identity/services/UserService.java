package com.wick66d.gamix_spring.identity.services;

import com.wick66d.gamix_spring.identity.entities.User;
import com.wick66d.gamix_spring.identity.repository.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class UserService {
    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public void ensureUserExists(Jwt jwt) {
        UUID userId = getCurrentUserId(jwt.getSubject());
        if (!userRepository.existsById(userId)) {
            String currentUsername = getCurrentUsername(jwt);
            String currentEmail = getCurrentEmail(jwt);
            if (currentEmail == null || currentEmail.isBlank() || currentUsername == null || currentUsername.isBlank()) {
                throw new IllegalStateException("Missing claim for : " + userId);
            }
            User user = new User(userId, currentEmail, currentUsername);
            try {
                userRepository.save(user);
            } catch (DataIntegrityViolationException ex) {
                if (userRepository.existsById(userId)) return;

                throw ex;
            }
        }
    }

    private UUID getCurrentUserId(String sub) {
        return UUID.fromString(sub);
    }

    private String getCurrentUsername(Jwt jwt) {
        return jwt.getClaimAsString("preferred_username");
    }

    private String getCurrentEmail(Jwt jwt) {
        return jwt.getClaimAsString("email");
    }
}
