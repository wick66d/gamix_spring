package com.wick66d.gamix_spring.store.seed;

import com.wick66d.gamix_spring.global_enums.Role;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;


@Getter
@Setter
public class UserSeedDTO {
    private UUID id;
    private String email;
    private String username;
    private String passwordHash;
    private Role role;

}
