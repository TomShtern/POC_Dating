package com.dating.user.controller;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.dating.common.exception.UnauthorizedException;
import com.dating.user.dto.request.UpdatePreferencesRequest;
import com.dating.user.dto.response.PreferencesResponse;
import com.dating.user.service.PreferenceService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

/**
 * REST Controller for user preferences management.
 */
@RestController
@RequestMapping("/api/users")
@SuppressWarnings("null")
public class PreferenceController {

    private static final Logger log = LoggerFactory.getLogger(PreferenceController.class);

    private final PreferenceService preferenceService;

    public PreferenceController(PreferenceService preferenceService) {
        this.preferenceService = preferenceService;
    }

    /**
     * Get user preferences.
     *
     * @param userId User UUID
     * @return 200 OK with preferences response
     */
    @GetMapping("/{userId}/preferences")
    public ResponseEntity<PreferencesResponse> getPreferences(@PathVariable UUID userId) {
        log.debug("Get preferences request for user: {}", userId);
        PreferencesResponse response = preferenceService.getPreferences(userId);
        return ResponseEntity.ok(response);
    }

    /**
     * Update user preferences.
     *
     * @param userId      User UUID
     * @param request     Updated preferences data
     * @param httpRequest HTTP request for authorization
     * @return 200 OK with updated preferences response
     */
    @PutMapping("/{userId}/preferences")
    public ResponseEntity<PreferencesResponse> updatePreferences(
            @PathVariable UUID userId,
            @Valid @RequestBody UpdatePreferencesRequest request,
            HttpServletRequest httpRequest) {
        log.debug("Update preferences request for user: {}", userId);

        // Authorization check - user can only update their own preferences
        UUID requestingUserId = getRequestingUserId(httpRequest);
        if (!userId.equals(requestingUserId)) {
            log.warn("Unauthorized preferences update attempt: {} tried to update {}", requestingUserId, userId);
            throw new UnauthorizedException("You can only update your own preferences");
        }

        PreferencesResponse response = preferenceService.updatePreferences(userId, request);
        return ResponseEntity.ok(response);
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
}
