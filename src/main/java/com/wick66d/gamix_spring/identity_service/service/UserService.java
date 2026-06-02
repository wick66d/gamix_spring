package com.wick66d.gamix_spring.identity_service.service;

import com.wick66d.gamix_spring.exception.*;
import com.wick66d.gamix_spring.identity_service.dto.UserDTO;
import com.wick66d.gamix_spring.identity_service.entities.*;
import com.wick66d.gamix_spring.identity_service.repository.TokenRepository;
import com.wick66d.gamix_spring.identity_service.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RequestBody;

import java.time.Instant;
import java.util.UUID;

@Service
public class UserService {
    private final UserRepository userRepository;
    private final TokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public UserService(UserRepository userRepository, TokenRepository tokenRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public RegisterResult register(RegisterRequest request){
            if(!this.userRepository.existsUserByEmail(request.getEmail())){
                if(!this.userRepository.existsUserByUsername(request.getUsername())) {
                    String hashedPassword = passwordEncoder.encode(request.getPassword());
                    UserDTO userDTO = new UserDTO(request.getEmail(), request.getUsername(), hashedPassword);
                    User user = new User(UUID.randomUUID(), userDTO.email(), userDTO.username(), hashedPassword);
                    this.userRepository.save(user);

                    String accessToken = jwtService.generateAccessToken(user);
                    String refreshTokenValue = jwtService.generateRefreshToken();
                    RefreshToken refreshToken = new RefreshToken();
                    refreshToken.setToken(refreshTokenValue);
                    refreshToken.setUser(user);
                    refreshToken.setExpiresAt(this.jwtService.getRefreshExpiration());
                    this.tokenRepository.save(refreshToken);
                    AuthResponse response = new AuthResponse(user.getId(), user.getUsername(), user.getRole());
                    return new RegisterResult(accessToken, refreshTokenValue, response);
                }
                else throw new UsernameExistsException("This username already exists");
            }
            else throw new EmailExistsException("This email already exists");
    }

    public LoginResult login(@RequestBody LoginRequest request){
        User user = this.userRepository.findUserByEmail(request.getEmail())
                .orElseThrow(() -> new EmailNotFoundException("A user with the specified email was not found"));
        if(!isAuthenticated(request.getPassword(), user.getPasswordHash())){
            throw new InvalidPasswordException("The password entered is incorrect");
        }
        String accessToken = this.jwtService.generateAccessToken(user);

        String refreshTokenValue = this.jwtService.generateRefreshToken();
        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setToken(refreshTokenValue);
        refreshToken.setUser(user);
        refreshToken.setExpiresAt(this.jwtService.getRefreshExpiration());
        this.tokenRepository.save(refreshToken);

        AuthResponse authResponse = new AuthResponse(user.getId(), user.getUsername(), user.getRole());

        return new LoginResult(accessToken, refreshTokenValue, authResponse);
    }

    public void logout(String refreshToken){
        RefreshToken token = tokenRepository.findByTokenAndRevokedFalse(refreshToken)
                .orElseThrow(() -> new InvalidTokenException("Token is invalid"));

        token.setRevoked(true);
        tokenRepository.save(token);
    }

    public String refresh(String refreshToken){
        RefreshToken token = tokenRepository.findByTokenAndRevokedFalse(refreshToken)
                .orElseThrow(() -> new InvalidTokenException("This token is invalid"));

        if(token.getExpiresAt().isBefore(Instant.now())){
            throw new TokenExpiredException("This token has been expired");
        }

        User user = token.getUser();
        return jwtService.generateAccessToken(user);
    }

    private boolean isAuthenticated(String rawPassword, String storedHashedPassword){
        return passwordEncoder.matches(rawPassword, storedHashedPassword);
    }
}
