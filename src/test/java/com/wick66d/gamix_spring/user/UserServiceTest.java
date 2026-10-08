package com.wick66d.gamix_spring.user;

import com.wick66d.gamix_spring.identity.entities.User;
import com.wick66d.gamix_spring.identity.repository.UserRepository;
import com.wick66d.gamix_spring.identity.services.UserService;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.oauth2.jwt.Jwt;

import java.sql.SQLException;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class UserServiceTest {
    private static final UUID USER_ID =
            UUID.fromString("20000000-0000-0000-0000-000000000002");
    private static final String USERNAME = "testUser";
    private static final String EMAIL = "test@user.com";
    @Mock
    private UserRepository userRepository;
    private UserService userService;

    @BeforeEach
    void setUp() {
        userService = new UserService(
                userRepository
        );
    }

    @Test
    void ensureUserExistsSavesUnknownUserFromTokenClaims() {
        when(userRepository.existsById(USER_ID)).thenReturn(false);

        userService.ensureUserExists(jwt(USERNAME, EMAIL));

        ArgumentCaptor<User> userCaptor =
                ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());

        User savedUser = userCaptor.getValue();

        assertEquals(USER_ID, savedUser.getId());
        assertEquals(USERNAME, savedUser.getUsername());
        assertEquals(EMAIL, savedUser.getEmail());
    }

    @Test
    void ensureUserExistsDoesNotSaveKnownUser() {
        when(userRepository.existsById(USER_ID)).thenReturn(true);

        userService.ensureUserExists(jwt(USERNAME, EMAIL));

        verify(userRepository, never()).save(any());
    }

    @Test
    void ensureUserExistsRejectsTokenWithoutEmail() {
        when(userRepository.existsById(USER_ID)).thenReturn(false);

        assertThrows(IllegalStateException.class,
                () -> userService.ensureUserExists(jwt(USERNAME, null)));

        verify(userRepository, never()).save(any());
    }

    @Test
    void ensureUserExistsRejectsTokenWithoutUsername() {
        when(userRepository.existsById(USER_ID)).thenReturn(false);

        assertThrows(IllegalStateException.class,
                () -> userService.ensureUserExists(jwt(null, EMAIL)));

        verify(userRepository, never()).save(any());
    }

    @Test
    void ensureUserExistsIgnoresLostRace() {
        DataIntegrityViolationException violationException = new
                DataIntegrityViolationException("duplicate key");

        when(userRepository.existsById(USER_ID)).thenReturn(false, true);

        when(userRepository.save(any())).thenThrow(violationException);

        assertDoesNotThrow(() -> userService.ensureUserExists(jwt(USERNAME, EMAIL)));

        verify(userRepository, times(2)).existsById(USER_ID);
    }

    @Test
    void ensureUserExistsRethrowsWhenUserStillMissing() {
        DataIntegrityViolationException violationException = new
                DataIntegrityViolationException("duplicate key");

        when(userRepository.existsById(USER_ID)).thenReturn(false, false);
        when(userRepository.save(any())).thenThrow(violationException);

        DataIntegrityViolationException thrown = assertThrows(
                DataIntegrityViolationException.class,
                () -> userService.ensureUserExists(jwt(USERNAME, EMAIL)));

        assertSame(violationException, thrown);
    }

    private static DataIntegrityViolationException violationOf(String constraintName) {
        return new DataIntegrityViolationException("constraint violated",
                new ConstraintViolationException("constraint violated", new SQLException(), constraintName));
    }

    private Jwt jwt(String username, String email) {
        Jwt.Builder builder = Jwt.withTokenValue("token")
                .header("alg", "none")
                .subject(USER_ID.toString());

        if (username != null) {
            builder.claim("preferred_username", username);
        }
        if (email != null) {
            builder.claim("email", email);
        }

        return builder.build();
    }
}
