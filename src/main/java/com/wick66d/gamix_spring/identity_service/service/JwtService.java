package com.wick66d.gamix_spring.identity_service.service;

import com.wick66d.gamix_spring.global_enums.Role;
import com.wick66d.gamix_spring.identity_service.config.JwtProperties;
import com.wick66d.gamix_spring.identity_service.entities.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

@Service
public class JwtService {
    private final JwtProperties jwtProperties;

    public JwtService(JwtProperties jwtProperties) {
        this.jwtProperties = jwtProperties;
    }

    private SecretKey getSigningKey(){
        return Keys.hmacShaKeyFor(jwtProperties.getSecret().getBytes(StandardCharsets.UTF_8));
    }

    public String generateAccessToken(User user){
        return Jwts.builder()
                .subject(user.getId().toString())
                .claims(Map.of("username", user.getUsername(), "role", user.getRole().name()))
                .issuedAt(new Date()).expiration(getExpirationDate(jwtProperties.getAccessExpiration()))
                .signWith(getSigningKey())
                .compact();
    }

    public String generateRefreshToken(){
        return UUID.randomUUID().toString(); //SecureRandom
    }

    public Instant getRefreshExpiration(){
        return Instant.now().plusMillis(jwtProperties.getRefreshExpiration());
    }

    private Date getExpirationDate(long expiration){
        return new Date(System.currentTimeMillis() + jwtProperties.getAccessExpiration());
    }

    public UUID extractUserId(String token){
        return UUID.fromString(extractClaim(token, Claims::getSubject));
    }

    public Date extractExpiration(String token){
        return extractClaim(token, Claims::getExpiration);
    }

    public String extractUsername(String token){
        return extractClaim(token, claims -> claims.get("username", String.class));
    }

    public <T> T extractClaim(String token, Function<Claims, T> resolver){
        return resolver.apply(extractAllClaims(token));
    }

    private Claims extractAllClaims(String token){
        return Jwts.parser().verifyWith(getSigningKey()).build().parseSignedClaims(token).getPayload();
    }


    public Role extractRole(String token){
        String role = extractClaim(token, claims -> claims.get("role", String.class));

        return Role.valueOf(role); //converts string to role
    }

    public boolean validateToken(String token, User user){
        final UUID uuid = extractUserId(token);
        return (uuid.equals(user.getId()) && !isTokenExpired(token));
    }

    private boolean isTokenExpired(String token) {
        return extractExpiration(token).before(new Date());
    }

    public boolean isTokenValid(String token){
        try{
            extractAllClaims(token);
            return true;        } catch (Exception ex){
            return false;
        }
    }
}
