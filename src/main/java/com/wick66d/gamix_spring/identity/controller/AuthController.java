package com.wick66d.gamix_spring.identity.controller;

import com.wick66d.gamix_spring.identity.entities.AuthResponse;
import com.wick66d.gamix_spring.identity.services.AuthService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/me")
    public AuthResponse getUserInfo(@AuthenticationPrincipal Jwt jwt){
        return this.authService.getUserInfo(jwt);
    }
}
