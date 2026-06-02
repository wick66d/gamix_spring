package com.wick66d.gamix_spring.identity_service.entities;

import com.wick66d.gamix_spring.global_enums.Role;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;
@Getter
@Setter
@AllArgsConstructor
public class AuthResponse {
    private UUID userId;
    private String username;
    private Role role;
}
