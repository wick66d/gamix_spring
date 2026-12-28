package com.wick66d.gamix_spring.identity.config;

import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;


@Slf4j
public class KeycloakRoleConverter implements Converter<Jwt, Collection<GrantedAuthority>> {
    @Override
    public Collection<GrantedAuthority> convert(@NonNull Jwt jwt) {
        Collection<GrantedAuthority> realmAuthorities = new ArrayList<>();

//  Collect realm roles
        Map<String, Object> realmAccess = jwt.getClaim("realm_access");
        if (realmAccess != null && realmAccess.get("roles") instanceof List<?> rawRoles) {
            for (Object role : rawRoles) {
                if (role instanceof String roleName) {
                    realmAuthorities.add(new SimpleGrantedAuthority(roleName));
                }
            }
        }
        log.info("Realm authorities : {}", realmAuthorities);
        return new ArrayList<>(realmAuthorities);
    }
}
