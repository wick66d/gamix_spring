package com.wick66d.gamix_spring.identity_service.entities;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
public class RegisterResult {
    private String accessToken;
    private String refreshToken;
    private AuthResponse authResponse;
}
