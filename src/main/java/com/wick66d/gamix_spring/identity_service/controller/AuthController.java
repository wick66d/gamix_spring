package com.wick66d.gamix_spring.identity_service.controller;

import com.wick66d.gamix_spring.exception.UnauthorizedException;
import com.wick66d.gamix_spring.identity_service.entities.*;
import com.wick66d.gamix_spring.identity_service.service.JwtService;
import com.wick66d.gamix_spring.identity_service.service.UserService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/auth")
public class AuthController {
    private final UserService userService;
    private final JwtService jwtService;

    public AuthController(UserService userService, JwtService jwtService) {
        this.userService = userService;
        this.jwtService = jwtService;
    }

    @GetMapping("/me")
    public ResponseEntity<String> me(Authentication auth){
        UUID userId = (UUID) auth.getPrincipal();

        return ResponseEntity.ok(userId.toString());
    }

    @PostMapping("/register")
    public ResponseEntity<RegisterResult> register(@RequestBody RegisterRequest request){
        return ResponseEntity.ok(userService.register(request));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@RequestBody LoginRequest request, HttpServletResponse response){
        LoginResult result = userService.login(request);

        addAccessCookie(response, result.getAccessToken());
        addRefreshCookie(response, result.getRefreshToken());

        return ResponseEntity.ok(result.getAuthResponse());
    }

    @PostMapping("/refresh")
    public ResponseEntity<Void> refresh(@CookieValue(value = "refresh_token", required = false) String refreshToken,
                                        HttpServletResponse response){
        if(refreshToken == null){
            throw new UnauthorizedException("Unauthorized access");
        }
        String accessToken = userService.refresh(refreshToken);
        addAccessCookie(response, accessToken);

        return ResponseEntity.ok().build();
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@CookieValue(value = "refresh_token", required = false)String refreshToken,
                                       HttpServletResponse response){
        if(refreshToken != null){
            userService.logout(refreshToken);
        }

        clearCookie(response, "access_token", "/auth/refresh");

        return ResponseEntity.ok().build();
    }

    private void clearCookie(HttpServletResponse response, String name, String path){
        ResponseCookie cookie = ResponseCookie
                .from(name, "").httpOnly(true).secure(false).sameSite("Lax")
                .path(path).maxAge(0).build();
        response.addHeader("Set-Cookie", cookie.toString());
    }


    private void addAccessCookie(HttpServletResponse response, String token){
        ResponseCookie cookie = ResponseCookie.from("access_token", token)
                .httpOnly(true).secure(false).path("/").sameSite("Lax").maxAge(600).build();

        response.addHeader("Set-Cookie", cookie.toString());
    }
    private void addRefreshCookie(HttpServletResponse response, String token) {
        ResponseCookie cookie = ResponseCookie.from("refresh_token", token)
                .httpOnly(true).secure(false).path("/auth/refresh")
                .sameSite("Lax").maxAge(60 * 60 * 24 * 30).build();

        response.addHeader("Set-Cookie", cookie.toString());
    }
}
