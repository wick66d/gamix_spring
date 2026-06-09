package com.wick66d.gamix_spring.identity_service.entities;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@AllArgsConstructor
public class AuthResponse {
    private String userId;
    private String username;
    private String email;
    private List<String> roles;
}
