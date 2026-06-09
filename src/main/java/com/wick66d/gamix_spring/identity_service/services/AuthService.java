package com.wick66d.gamix_spring.identity_service.services;

import com.wick66d.gamix_spring.identity_service.config.KeycloakRoleConverter;
import com.wick66d.gamix_spring.identity_service.entities.AuthResponse;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

@Service
public class AuthService {
    private final KeycloakRoleConverter keycloakRoleConverter = new KeycloakRoleConverter();

    public AuthResponse getUserInfo(Jwt jwt){
        return new AuthResponse(getCurrentUserId(jwt), getCurrentUsername(jwt), getCurrentEmail(jwt), getRealmRoles(jwt));
    }
    private String getCurrentUserId(Jwt jwt){
        return jwt.getSubject();
    }
    private String getCurrentUsername( Jwt jwt){
        return jwt.getClaimAsString("preferred_username");
    }

    private String getCurrentEmail(Jwt jwt){
        return jwt.getClaimAsString("email");
    }

    private List<String> getRealmRoles(Jwt jwt){
        Map<String, Object> realmAccess = jwt.getClaim("realm_access");
        if(realmAccess != null && realmAccess.containsKey("roles")) {
            return (List<String>) realmAccess.get("roles");
        }
        return new ArrayList<>();
    }

}
