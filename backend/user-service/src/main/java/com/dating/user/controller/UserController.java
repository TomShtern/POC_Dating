package com.dating.user.controller;

import com.dating.common.exception.UnauthorizedException;
import com.dating.user.dto.request.UpdateUserRequest;
import com.dating.user.dto.response.UserResponse;
import com.dating.user.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * REST Controller for user profile management.
 * Handles user CRUD operations.
 */
@RestController
@RequestMapping("/api/users")
public class UserController {

    private static final Logger log = LoggerFactory.getLogger(UserController.class);

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    /**
     * Get user profile by ID.
     *
     * @param userId User UUID
     * @return 200 OK with user response
     */
    @GetMapping("/{userId}")
    @SuppressWarnings("null")
    public ResponseEntity<UserResponse> getUser(@PathVariable UUID userId) {
        log.debug("Get user request for: {}", userId);
        UserResponse response = userService.getUserById(userId);
        return ResponseEntity.ok(response);
    }

    /**
     * Update user profile.
     *
     * @param userId      User UUID
     * @param request     Updated user data
     * @param httpRequest HTTP request for authorization
     * @return 200 OK with updated user response
     */
    @PutMapping("/{userId}")
    @SuppressWarnings("null")
    public ResponseEntity<UserResponse> updateUser(
            @PathVariable UUID userId,
            @Valid @RequestBody UpdateUserRequest request,
            HttpServletRequest httpRequest) {
        log.debug("Update user request for: {}", userId);

        // Authorization check - user can only update their own profile
        UUID requestingUserId = getRequestingUserId(httpRequest);
        if (!userId.equals(requestingUserId)) {
            log.warn("Unauthorized update attempt: {} tried to update {}", requestingUserId, userId);
            throw new UnauthorizedException("You can only update your own profile");
        }

        UserResponse response = userService.updateUser(userId, request);
        return ResponseEntity.ok(response);
    }

    /**
     * Delete user account (soft delete).
     *
     * @param userId      User UUID
     * @param httpRequest HTTP request for authorization
     * @return 204 No Content
     */
    @DeleteMapping("/{userId}")
    public ResponseEntity<Void> deleteUser(
            @PathVariable UUID userId,
            HttpServletRequest httpRequest) {
        log.debug("Delete user request for: {}", userId);

        // Authorization check - user can only delete their own account
        UUID requestingUserId = getRequestingUserId(httpRequest);
        if (!userId.equals(requestingUserId)) {
            log.warn("Unauthorized delete attempt: {} tried to delete {}", requestingUserId, userId);
            throw new UnauthorizedException("You can only delete your own account");
        }

        userService.deleteUser(userId);
        return ResponseEntity.noContent().build();
    }

    /**
     * Extract requesting user ID from X-User-Id header.
     *
     * @param request HTTP request
     * @return User UUID
     */
    private UUID getRequestingUserId(HttpServletRequest request) {
        String userIdHeader = request.getHeader("X-User-Id");
        if (userIdHeader == null || userIdHeader.isBlank()) {
            throw new UnauthorizedException("Missing X-User-Id header");
        }
        return UUID.fromString(userIdHeader);
    }

    /**
     * Get candidate users for matching.
     * Used by Match Service and Recommendation Service.
     *
     * @param userId      User UUID requesting candidates
     * @param minAge      Minimum age filter (default 18)
     * @param maxAge      Maximum age filter (default 100)
     * @param maxDistance Maximum distance in km (default 100)
     * @param excludeIds  List of user IDs to exclude
     * @return 200 OK with list of candidate users
     */
    @GetMapping("/{userId}/candidates")
    @SuppressWarnings("null")
    public ResponseEntity<List<UserResponse>> getCandidates(
            @PathVariable UUID userId,
            @RequestParam(defaultValue = "18") int minAge,
            @RequestParam(defaultValue = "100") int maxAge,
            @RequestParam(defaultValue = "100") int maxDistance,
            @RequestParam(required = false) List<UUID> excludeIds) {
        log.debug("Get candidates request for user: {}, minAge: {}, maxAge: {}, maxDistance: {}",
                userId, minAge, maxAge, maxDistance);
        List<UserResponse> candidates = userService.getCandidates(userId, minAge, maxAge,
                maxDistance, excludeIds);
        return ResponseEntity.ok(candidates);
    }

    /**
     * Get multiple users by their IDs.
     * Used for batch fetching user profiles.
     *
     * @param userIds List of user UUIDs
     * @return 200 OK with list of user responses
     */
    @PostMapping("/batch")
    @SuppressWarnings("null")
    public ResponseEntity<List<UserResponse>> getUsersByIds(
            @RequestBody List<UUID> userIds) {
        log.debug("Batch get users request, count: {}", userIds != null ? userIds.size() : 0);

        if (userIds == null) {
            return ResponseEntity.badRequest().build();
        }

        List<UserResponse> users = userService.getUsersByIds(userIds);
        return ResponseEntity.ok(users);
    }
}
