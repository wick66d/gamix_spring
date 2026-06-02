package com.wick66d.gamix_spring.identity_service.entities;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class LoginResult {
    private String accessToken;
    private String refreshToken;
    private AuthResponse authResponse;
}
