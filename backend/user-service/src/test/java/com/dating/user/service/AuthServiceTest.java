package com.dating.user.service;

import com.dating.user.dto.request.LoginRequest;
import com.dating.user.dto.request.RegisterRequest;
import com.dating.user.dto.response.AuthResponse;
import com.dating.user.event.UserEventPublisher;
import com.dating.user.exception.InvalidCredentialsException;
import com.dating.user.exception.UserAlreadyExistsException;
import com.dating.user.model.User;
import com.dating.user.repository.UserPreferenceRepository;
import com.dating.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for AuthService.
 */
@ExtendWith(MockitoExtension.class)
@SuppressWarnings("null")
class AuthServiceTest {

    private static final String TEST_EMAIL = "test@example.com";
    private static final String TEST_USERNAME = "testuser";
    private static final String TEST_PASSWORD = "Password123!";
    private static final String ACCESS_TOKEN = "access_token";
    private static final String REFRESH_TOKEN = "refresh_token";
    private static final String HASHED_PASSWORD = "$2a$12$hashedpassword";
    private static final String FIRST_NAME = "John";
    private static final String LAST_NAME = "Doe";
    private static final String STATUS_ACTIVE = "ACTIVE";

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserPreferenceRepository userPreferenceRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private TokenService tokenService;

    @Mock
    private UserEventPublisher eventPublisher;

    @InjectMocks
    private AuthService authService;

    private RegisterRequest registerRequest;
    private LoginRequest loginRequest;
    private User testUser;

    @BeforeEach
    @SuppressWarnings("unused")
    void setUp() {
        registerRequest = RegisterRequest.builder()
                .email(TEST_EMAIL)
                .username(TEST_USERNAME)
                .password(TEST_PASSWORD)
                .firstName(FIRST_NAME)
                .lastName(LAST_NAME)
                .dateOfBirth(LocalDate.of(1990, 1, 1))
                .gender("MALE")
                .build();

        loginRequest = LoginRequest.builder()
                .email(TEST_EMAIL)
                .password(TEST_PASSWORD)
                .build();

        testUser = User.builder()
                .id(UUID.randomUUID())
                .email(TEST_EMAIL)
                .username(TEST_USERNAME)
                .passwordHash(HASHED_PASSWORD)
                .firstName(FIRST_NAME)
                .lastName(LAST_NAME)
                .status(STATUS_ACTIVE)
                .build();
    }

    @Test
    @DisplayName("Should register user successfully")
    void registerShouldSucceed() {
        // Arrange
        when(userRepository.existsByEmail(registerRequest.getEmail())).thenReturn(false);
        when(userRepository.existsByUsername(registerRequest.getUsername())).thenReturn(false);
        when(passwordEncoder.encode(registerRequest.getPassword())).thenReturn(HASHED_PASSWORD);
        when(userRepository.save(any(User.class))).thenReturn(testUser);
        when(userPreferenceRepository.save(any())).thenReturn(null);
        when(tokenService.generateAccessToken(testUser.getId())).thenReturn(ACCESS_TOKEN);
        when(tokenService.createRefreshToken(testUser)).thenReturn(REFRESH_TOKEN);
        when(tokenService.getAccessTokenExpirationSeconds()).thenReturn(900L);

        // Act
        AuthResponse response = authService.register(registerRequest);

        // Assert
        assertNotNull(response);
        assertEquals(ACCESS_TOKEN, response.getToken());
        assertEquals(REFRESH_TOKEN, response.getRefreshToken());
        assertEquals(TEST_EMAIL, response.getEmail());
        assertEquals(TEST_USERNAME, response.getUsername());
        assertEquals(testUser.getId(), response.getUserId());

        verify(userRepository).save(any(User.class));
        verify(userPreferenceRepository).save(any());
        verify(eventPublisher).publishUserRegistered(testUser.getId(), testUser.getEmail(), testUser.getUsername());
    }

    @Test
    @DisplayName("Should throw exception when email already exists")
    void registerShouldThrowWhenEmailExists() {
        // Arrange
        when(userRepository.existsByEmail(registerRequest.getEmail())).thenReturn(true);

        // Act & Assert
        UserAlreadyExistsException exception = assertThrows(
                UserAlreadyExistsException.class,
                () -> authService.register(registerRequest));

        assertTrue(exception.getMessage().contains("Email already registered"));
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should throw exception when username already exists")
    void registerShouldThrowWhenUsernameExists() {
        // Arrange
        when(userRepository.existsByEmail(registerRequest.getEmail())).thenReturn(false);
        when(userRepository.existsByUsername(registerRequest.getUsername())).thenReturn(true);

        // Act & Assert
        UserAlreadyExistsException exception = assertThrows(
                UserAlreadyExistsException.class,
                () -> authService.register(registerRequest));

        assertTrue(exception.getMessage().contains("Username already taken"));
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should login user successfully")
    void loginShouldSucceed() {
        // Arrange
        when(userRepository.findActiveByEmail(loginRequest.getEmail())).thenReturn(Optional.of(testUser));
        when(passwordEncoder.matches(loginRequest.getPassword(), testUser.getPasswordHash())).thenReturn(true);
        when(userRepository.save(any(User.class))).thenReturn(testUser);
        when(tokenService.generateAccessToken(testUser.getId())).thenReturn(ACCESS_TOKEN);
        when(tokenService.createRefreshToken(testUser)).thenReturn(REFRESH_TOKEN);
        when(tokenService.getAccessTokenExpirationSeconds()).thenReturn(900L);

        // Act
        AuthResponse response = authService.login(loginRequest);

        // Assert
        assertNotNull(response);
        assertEquals(ACCESS_TOKEN, response.getToken());
        assertEquals(REFRESH_TOKEN, response.getRefreshToken());
        assertEquals(TEST_EMAIL, response.getEmail());
        assertEquals(TEST_USERNAME, response.getUsername());
        assertEquals(testUser.getId(), response.getUserId());
    }

    @Test
    @DisplayName("Should throw exception when user not found")
    void loginShouldThrowWhenUserNotFound() {
        // Arrange
        when(userRepository.findActiveByEmail(loginRequest.getEmail())).thenReturn(Optional.empty());

        // Act & Assert
        InvalidCredentialsException exception = assertThrows(
                InvalidCredentialsException.class,
                () -> authService.login(loginRequest));

        assertEquals("Invalid email or password", exception.getMessage());
    }

    @Test
    @DisplayName("Should throw exception when password is invalid")
    void loginShouldThrowWhenPasswordInvalid() {
        // Arrange
        when(userRepository.findActiveByEmail(loginRequest.getEmail())).thenReturn(Optional.of(testUser));
        when(passwordEncoder.matches(loginRequest.getPassword(), testUser.getPasswordHash())).thenReturn(false);

        // Act & Assert
        InvalidCredentialsException exception = assertThrows(
                InvalidCredentialsException.class,
                () -> authService.login(loginRequest));

        assertEquals("Invalid email or password", exception.getMessage());
    }

    @Test
    @DisplayName("Should logout user successfully")
    void logoutShouldSucceed() {
        // Arrange
        UUID userId = UUID.randomUUID();

        // Act
        authService.logout(userId, "dummy-token");

        // Assert
        verify(tokenService).revokeAllUserTokens(userId);
    }
}
