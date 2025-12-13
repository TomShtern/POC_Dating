package com.dating.user.service;

import com.dating.user.dto.request.UpdateUserRequest;
import com.dating.user.dto.response.UserResponse;
import com.dating.user.event.UserEventPublisher;
import com.dating.user.exception.UserNotFoundException;
import com.dating.user.mapper.UserMapper;
import com.dating.user.model.User;
import com.dating.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for UserService.
 */
@ExtendWith(MockitoExtension.class)
@SuppressWarnings("null")
class UserServiceTest {

    private static final String TEST_EMAIL = "test@example.com";
    private static final String TEST_USERNAME = "testuser";
    private static final String FIRST_NAME = "John";
    private static final String LAST_NAME = "Doe";
    private static final String UPDATED_FIRST_NAME = "Jane";
    private static final String UPDATED_LAST_NAME = "Smith";
    private static final String UPDATED_BIO = "New bio";
    private static final String ERROR_USER_NOT_FOUND = "User not found";

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserMapper userMapper;

    @Mock
    private UserEventPublisher eventPublisher;

    @InjectMocks
    private UserService userService;

    private User testUser;
    private UserResponse userResponse;
    private UUID userId;

    @BeforeEach
    @SuppressWarnings("unused")
    void setUp() {
        userId = UUID.randomUUID();

        testUser = User.builder()
                .id(userId)
                .email(TEST_EMAIL)
                .username(TEST_USERNAME)
                .passwordHash("$2a$12$hashedpassword")
                .firstName(FIRST_NAME)
                .lastName(LAST_NAME)
                .status("ACTIVE")
                .build();

        userResponse = UserResponse.builder()
                .id(userId)
                .email(TEST_EMAIL)
                .username(TEST_USERNAME)
                .firstName(FIRST_NAME)
                .lastName(LAST_NAME)
                .build();
    }

    @Test
    @DisplayName("Should get user by ID successfully")
    void getUserByIdShouldSucceed() {
        // Arrange
        when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
        when(userMapper.toUserResponse(testUser)).thenReturn(userResponse);

        // Act
        UserResponse response = userService.getUserById(userId);

        // Assert
        assertNotNull(response);
        assertEquals(userId, response.getId());
        assertEquals(TEST_EMAIL, response.getEmail());
        verify(userRepository).findById(userId);
    }

    @Test
    @DisplayName("Should throw exception when user not found")
    void getUserByIdShouldThrowWhenNotFound() {
        // Arrange
        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        // Act & Assert
        UserNotFoundException exception = assertThrows(
                UserNotFoundException.class,
                () -> userService.getUserById(userId));

        assertTrue(exception.getMessage().contains(ERROR_USER_NOT_FOUND));
    }

    @Test
    @DisplayName("Should update user successfully")
    void updateUserShouldSucceed() {
        // Arrange
        UpdateUserRequest request = UpdateUserRequest.builder()
                .firstName(UPDATED_FIRST_NAME)
                .lastName(UPDATED_LAST_NAME)
                .bio(UPDATED_BIO)
                .build();

        when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
        when(userRepository.save(any(User.class))).thenReturn(testUser);

        UserResponse updatedResponse = UserResponse.builder()
                .id(userId)
                .email(TEST_EMAIL)
                .username(TEST_USERNAME)
                .firstName(UPDATED_FIRST_NAME)
                .lastName(UPDATED_LAST_NAME)
                .bio(UPDATED_BIO)
                .build();
        when(userMapper.toUserResponse(any(User.class))).thenReturn(updatedResponse);

        // Act
        UserResponse response = userService.updateUser(userId, request);

        // Assert
        assertNotNull(response);
        assertEquals(UPDATED_FIRST_NAME, response.getFirstName());
        assertEquals(UPDATED_LAST_NAME, response.getLastName());
        assertEquals(UPDATED_BIO, response.getBio());

        verify(userRepository).save(any(User.class));
        verify(eventPublisher).publishUserUpdated(userId, "profile");
    }

    @Test
    @DisplayName("Should throw exception when updating non-existent user")
    void updateUserShouldThrowWhenNotFound() {
        // Arrange
        UpdateUserRequest request = UpdateUserRequest.builder()
                .firstName(UPDATED_FIRST_NAME)
                .build();

        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        // Act & Assert
        UserNotFoundException exception = assertThrows(
                UserNotFoundException.class,
                () -> userService.updateUser(userId, request));

        assertTrue(exception.getMessage().contains(ERROR_USER_NOT_FOUND));
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should delete user successfully (soft delete)")
    void deleteUserShouldSucceed() {
        // Arrange
        when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
        when(userRepository.save(any(User.class))).thenReturn(testUser);

        // Act
        userService.deleteUser(userId);

        // Assert
        assertEquals("DELETED", testUser.getStatus());
        verify(userRepository).save(testUser);
        verify(eventPublisher).publishUserDeleted(userId);
    }

    @Test
    @DisplayName("Should throw exception when deleting non-existent user")
    void deleteUserShouldThrowWhenNotFound() {
        // Arrange
        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        // Act & Assert
        UserNotFoundException exception = assertThrows(
                UserNotFoundException.class,
                () -> userService.deleteUser(userId));

        assertTrue(exception.getMessage().contains(ERROR_USER_NOT_FOUND));
        verify(userRepository, never()).save(any());
        verify(eventPublisher, never()).publishUserDeleted(any());
    }

    @Test
    @DisplayName("Should update only provided fields")
    void updateUserShouldSupportPartialUpdate() {
        // Arrange
        UpdateUserRequest request = UpdateUserRequest.builder()
                .firstName(UPDATED_FIRST_NAME)
                .build();

        when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
        when(userRepository.save(any(User.class))).thenReturn(testUser);
        when(userMapper.toUserResponse(any(User.class))).thenReturn(userResponse);

        // Act
        userService.updateUser(userId, request);

        // Assert
        assertEquals(UPDATED_FIRST_NAME, testUser.getFirstName());
        assertEquals(LAST_NAME, testUser.getLastName()); // Should remain unchanged
        verify(userRepository).save(testUser);
    }
}
