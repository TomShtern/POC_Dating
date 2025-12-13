package com.dating.recommendation.controller;

import com.dating.recommendation.dto.response.RecommendationListResponse;
import com.dating.recommendation.dto.response.RecommendedUserResponse;
import com.dating.recommendation.dto.response.ScoreFactors;
import com.dating.recommendation.dto.response.RecommendationResponse;
import com.dating.recommendation.dto.response.ScoreResponse;
import com.dating.recommendation.exception.GlobalExceptionHandler;
import com.dating.recommendation.exception.UserNotFoundException;
import com.dating.recommendation.service.RecommendationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.*;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Unit tests for RecommendationController.
 * Tests REST endpoints, status codes, and error handling.
 */
@ExtendWith(MockitoExtension.class)
@SuppressWarnings("null")
class RecommendationControllerTest {

        private static final String BASE_URL = "/api/recommendations/{userId}";
        private static final String HEADER_USER_ID = "X-User-Id";
        private static final String JSON_STATUS = "$.status";
        private static final String NOT_A_UUID = "not-a-uuid";

        @Mock
        private RecommendationService recommendationService;

        @InjectMocks
        private RecommendationController recommendationController;

        private MockMvc mockMvc;

        private UUID userId;
        private UUID targetId;
        private RecommendationListResponse recommendationListResponse;

        @BeforeEach
        @SuppressWarnings("unused")
        void setUp() {
                mockMvc = MockMvcBuilders.standaloneSetup(recommendationController)
                                .setControllerAdvice(new GlobalExceptionHandler())
                                .addInterceptors() // Allow MockMvc requests without real HttpServletRequest filtering
                                .build();

                userId = UUID.randomUUID();
                targetId = UUID.randomUUID();

                // Create test data
                RecommendedUserResponse recommendedUser = RecommendedUserResponse.builder()
                                .id(targetId)
                                .name("testcandidate")
                                .age(28)
                                .profilePictureUrl("https://example.com/photo.jpg")
                                .bio("Test bio")
                                .build();

                RecommendationResponse recResponse = RecommendationResponse.builder()
                                .id(UUID.randomUUID())
                                .recommendedUser(recommendedUser)
                                .score(85)
                                .scoreFactors(ScoreFactors.builder().build())
                                .reason("Test reason")
                                .build();

                recommendationListResponse = RecommendationListResponse.builder()
                                .recommendations(List.of(recResponse))
                                .total(1)
                                .build();
        }

        @Nested
        @DisplayName("GET /api/recommendations/{userId}")
        @SuppressWarnings("unused")
        class GetRecommendationsEndpointTests {

                @Test
                @DisplayName("Should return 200 with recommendations")
                void getRecommendationsShouldSucceed() throws Exception {
                        // Arrange
                        when(recommendationService.getRecommendations(eq(userId), any(), any()))
                                        .thenReturn(recommendationListResponse);

                        // Act & Assert
                        mockMvc.perform(get("/api/recommendations/{userId}", userId)
                                        .header("X-User-Id", userId.toString())
                                        .contentType(MediaType.APPLICATION_JSON))
                                        .andExpect(status().isOk())
                                        .andExpect(jsonPath("$.recommendations").isArray())
                                        .andExpect(jsonPath("$.recommendations.length()").value(1))
                                        .andExpect(jsonPath("$.recommendations[0].score").value(85))
                                        .andExpect(jsonPath("$.recommendations[0].recommendedUser.name")
                                                        .value("testcandidate"));

                        verify(recommendationService).getRecommendations(eq(userId), any(), any());
                }

                @Test
                @DisplayName("Should return 200 with empty list when no recommendations")
                void getRecommendationsShouldReturnEmptyListWhenNoneFound() throws Exception {
                        // Arrange
                        RecommendationListResponse emptyResponse = RecommendationListResponse.builder()
                                        .recommendations(List.of())
                                        .total(0)
                                        .build();
                        when(recommendationService.getRecommendations(eq(userId), any(), any()))
                                        .thenReturn(emptyResponse);

                        // Act & Assert
                        // Act & Assert
                        mockMvc.perform(get(BASE_URL, userId)
                                        .header(HEADER_USER_ID, userId.toString())
                                        .contentType(MediaType.APPLICATION_JSON))
                                        .andExpect(status().isOk())
                                        .andExpect(jsonPath("$.recommendations").isArray())
                                        .andExpect(jsonPath("$.recommendations.length()").value(0));
                }

                @Test
                @DisplayName("Should return 404 when user not found")
                void getRecommendationsShouldReturn404WhenUserNotFound() throws Exception {
                        // Arrange
                        when(recommendationService.getRecommendations(eq(userId), any(), any()))
                                        .thenThrow(new UserNotFoundException(userId));

                        // Act & Assert
                        mockMvc.perform(get(BASE_URL, userId)
                                        .header(HEADER_USER_ID, userId.toString())
                                        .contentType(MediaType.APPLICATION_JSON))
                                        .andExpect(status().isNotFound())
                                        .andExpect(jsonPath(JSON_STATUS).value(404));
                }

                @Test
                @DisplayName("Should return 400 for invalid UUID")
                void getRecommendationsShouldReturn400ForInvalidUuid() throws Exception {
                        // Act & Assert
                        mockMvc.perform(get(BASE_URL, NOT_A_UUID)
                                        .header(HEADER_USER_ID, NOT_A_UUID)
                                        .contentType(MediaType.APPLICATION_JSON))
                                        .andExpect(status().isBadRequest())
                                        .andExpect(jsonPath(JSON_STATUS).value(400));
                }
        }

        @Nested
        @DisplayName("GET /api/recommendations/{userId}/{targetId}/score")
        @SuppressWarnings("unused")
        class GetCompatibilityScoreEndpointTests {

                @Test
                @DisplayName("Should return 200 with compatibility score")
                void getCompatibilityScoreShouldSucceed() throws Exception {
                        // Arrange
                        ScoreResponse scoreResponse = ScoreResponse.builder()
                                        .score(85)
                                        .factors(Map.of("age-compatibility", 90, "location", 80))
                                        .build();

                        when(recommendationService.getCompatibilityScore(userId, targetId))
                                        .thenReturn(scoreResponse);

                        // Act & Assert
                        mockMvc.perform(get("/api/recommendations/{userId}/{targetId}/score",
                                        userId, targetId)
                                        .contentType(MediaType.APPLICATION_JSON))
                                        .andExpect(status().isOk())
                                        .andExpect(jsonPath("$.score").value(85))
                                        .andExpect(jsonPath("$.factors").exists());

                        verify(recommendationService).getCompatibilityScore(userId, targetId);
                }

                @Test
                @DisplayName("Should return 404 when user not found")
                void getCompatibilityScoreShouldReturn404WhenUserNotFound() throws Exception {
                        // Arrange
                        when(recommendationService.getCompatibilityScore(userId, targetId))
                                        .thenThrow(new UserNotFoundException(userId));

                        // Act & Assert
                        mockMvc.perform(get("/api/recommendations/{userId}/{targetId}/score",
                                        userId, targetId)
                                        .contentType(MediaType.APPLICATION_JSON))
                                        .andExpect(status().isNotFound())
                                        .andExpect(jsonPath("$.status").value(404));
                }

                @Test
                @DisplayName("Should return 404 when target not found")
                void getCompatibilityScoreShouldReturn404WhenTargetNotFound() throws Exception {
                        // Arrange
                        when(recommendationService.getCompatibilityScore(userId, targetId))
                                        .thenThrow(new UserNotFoundException(targetId));

                        // Act & Assert
                        mockMvc.perform(get("/api/recommendations/{userId}/{targetId}/score",
                                        userId, targetId)
                                        .contentType(MediaType.APPLICATION_JSON))
                                        .andExpect(status().isNotFound())
                                        .andExpect(jsonPath("$.status").value(404));
                }
        }

        @Nested
        @DisplayName("POST /api/recommendations/{userId}/refresh")
        @SuppressWarnings("unused")
        class RefreshRecommendationsEndpointTests {

                @Test
                @DisplayName("Should return 204 No Content on successful refresh")
                void refreshRecommendationsShouldSucceed() throws Exception {
                        // Arrange
                        doNothing().when(recommendationService).refreshRecommendations(userId);

                        // Act & Assert - Controller returns 204 No Content
                        mockMvc.perform(post("/api/recommendations/{userId}/refresh", userId)
                                        .header("X-User-Id", userId.toString())
                                        .contentType(MediaType.APPLICATION_JSON))
                                        .andExpect(status().isNoContent());

                        verify(recommendationService).refreshRecommendations(userId);
                }

                @Test
                @DisplayName("Should return 404 when user not found during refresh")
                void refreshRecommendationsShouldReturn404WhenUserNotFound() throws Exception {
                        // Arrange
                        doThrow(new UserNotFoundException(userId)).when(recommendationService)
                                        .refreshRecommendations(userId);

                        // Act & Assert
                        mockMvc.perform(post(BASE_URL + "/refresh", userId)
                                        .header(HEADER_USER_ID, userId.toString())
                                        .contentType(MediaType.APPLICATION_JSON))
                                        .andExpect(status().isNotFound());
                }

                @Test
                @DisplayName("Should return 401 when user not authorized")
                void refreshRecommendationsShouldReturn401WhenUnauthorized() throws Exception {
                        // Act & Assert - Different user ID in header vs path
                        UUID otherUserId = UUID.randomUUID();
                        mockMvc.perform(post(BASE_URL + "/refresh", userId)
                                        .header(HEADER_USER_ID, otherUserId.toString())
                                        .contentType(MediaType.APPLICATION_JSON))
                                        .andExpect(status().isUnauthorized());
                }
        }

        @Nested
        @DisplayName("Error handling tests")
        @SuppressWarnings("unused")
        class ErrorHandlingTests {

                @Test
                @DisplayName("Should return 500 for unexpected errors")
                void unexpectedExceptionShouldReturn500() throws Exception {
                        // Arrange
                        when(recommendationService.getRecommendations(eq(userId), any(), any()))
                                        .thenThrow(new RuntimeException("Unexpected error"));

                        // Act & Assert
                        mockMvc.perform(get(BASE_URL, userId)
                                        .header(HEADER_USER_ID, userId.toString())
                                        .contentType(MediaType.APPLICATION_JSON))
                                        .andExpect(status().isInternalServerError())
                                        .andExpect(jsonPath(JSON_STATUS).value(500))
                                        .andExpect(jsonPath("$.message").value("Unexpected error"));
                }
        }
}
