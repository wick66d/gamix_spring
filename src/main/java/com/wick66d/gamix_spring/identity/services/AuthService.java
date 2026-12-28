package com.wick66d.gamix_spring.identity.services;

import com.wick66d.gamix_spring.identity.entities.AuthResponse;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class AuthService {

    public AuthResponse getUserInfo(Jwt jwt) {
        return new AuthResponse(getCurrentUserId(jwt), getCurrentUsername(jwt), getCurrentEmail(jwt), getRealmRoles(jwt));
    }

    private String getCurrentUserId(Jwt jwt) {
        return jwt.getSubject();
    }

    private String getCurrentUsername(Jwt jwt) {
        return jwt.getClaimAsString("preferred_username");
    }

    private String getCurrentEmail(Jwt jwt) {
        return jwt.getClaimAsString("email");
    }
    
    private List<String> getRealmRoles(Jwt jwt) {
        Map<String, Object> realmAccess = jwt.getClaim("realm_access");
        if (realmAccess != null && realmAccess.get("roles") instanceof List<?> rawRoles) {
            return rawRoles.stream().filter(String.class::isInstance).map(String.class::cast).toList();
        }
        return List.of();
    }

}
