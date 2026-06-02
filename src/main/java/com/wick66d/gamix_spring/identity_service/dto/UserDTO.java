package com.wick66d.gamix_spring.identity_service.dto;

import java.util.UUID;

public record UserDTO(String email, String username, String passwordHash) {

}
