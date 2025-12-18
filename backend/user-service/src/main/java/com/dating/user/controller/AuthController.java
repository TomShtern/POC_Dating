package com.dating.user.controller;

import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.dating.user.dto.request.LoginRequest;
import com.dating.user.dto.request.RefreshTokenRequest;
import com.dating.user.dto.request.RegisterRequest;
import com.dating.user.dto.response.AuthResponse;
import com.dating.user.service.AuthService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

/**
 * REST Controller for authentication operations.
 * Handles registration, login, token refresh, and logout.
 */
@RestController
@RequestMapping("/api/users/auth")
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /**
     * Register a new user.
     *
     * @param request Registration details
     * @return 201 Created with auth response
     */
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        log.debug("Registration request for email: {}", request.getEmail());
        AuthResponse response = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Login user with email and password.
     *
     * @param request Login credentials
     * @return 200 OK with auth response
     */
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        log.debug("Login request for email: {}", request.getEmail());
        AuthResponse response = authService.login(request);
        return ResponseEntity.ok(response);
    }

    /**
     * Refresh access token using refresh token.
     *
     * @param request Refresh token
     * @return 200 OK with new auth response
     */
    @PostMapping("/refresh")
    @SuppressWarnings("null")
    public ResponseEntity<AuthResponse> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        log.debug("Token refresh request");
        AuthResponse response = authService.refresh(request);
        return ResponseEntity.ok(response);
    }

    /**
     * Logout user by revoking all refresh tokens and blacklisting access token.
     *
     * @param request HTTP request containing user ID and Authorization header
     * @return 200 OK with success message
     */
    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout(HttpServletRequest request) {
        UUID userId = (UUID) request.getAttribute("userId");
        if (userId != null) {
            // Extract access token from Authorization header for blacklisting
            String authHeader = request.getHeader("Authorization");
            String accessToken = null;
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                accessToken = authHeader.substring(7);
            }
            authService.logout(userId, accessToken);
        }
        return ResponseEntity.ok(Map.of("message", "Logged out successfully"));
    }
}
