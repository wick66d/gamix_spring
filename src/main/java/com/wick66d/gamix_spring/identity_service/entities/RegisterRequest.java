package com.wick66d.gamix_spring.identity_service.entities;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RegisterRequest {
    @NotBlank
    @Email
    private String email;
    @NotBlank
    @Size(min = 6, max = 24)
    private String username;
    @NotBlank
    @Size(min = 6, max = 24)
    private String password;
}
