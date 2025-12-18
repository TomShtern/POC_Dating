package com.dating.recommendation.service;

import com.dating.recommendation.client.UserServiceClient;
import com.dating.recommendation.config.CacheConfig;
import com.dating.recommendation.dto.UserProfileDto;
import com.dating.recommendation.dto.response.*;
import com.dating.recommendation.mapper.RecommendationMapper;
import com.dating.recommendation.model.Recommendation;
import com.dating.recommendation.repository.RecommendationRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Main service for generating and managing recommendations.
 */
@Service
@Slf4j
public class RecommendationService {

    private final RecommendationRepository recommendationRepository;
    private final UserServiceClient userServiceClient;
    private final ScoringService scoringService;
    private final PreferenceAnalyzerService preferenceAnalyzerService;
    private final RecommendationMapper recommendationMapper;

    private final RecommendationService self;

    public RecommendationService(RecommendationRepository recommendationRepository,
            UserServiceClient userServiceClient,
            ScoringService scoringService,
            PreferenceAnalyzerService preferenceAnalyzerService,
            RecommendationMapper recommendationMapper,
            @org.springframework.context.annotation.Lazy RecommendationService self) {
        this.recommendationRepository = recommendationRepository;
        this.userServiceClient = userServiceClient;
        this.scoringService = scoringService;
        this.preferenceAnalyzerService = preferenceAnalyzerService;
        this.recommendationMapper = recommendationMapper;
        this.self = self;
    }

    @Value("${recommendation.default-algorithm:v1}")
    private String defaultAlgorithm;

    @Value("${recommendation.cache-ttl-hours:24}")
    private int cacheTtlHours;

    @Value("${recommendation.default-limit:10}")
    private int defaultLimit;

    @Value("${recommendation.max-limit:50}")
    private int maxLimit;

    private static final String INTEREST_MATCH = "interestMatch";
    private static final String AGE_COMPATIBILITY = "ageCompatibility";
    private static final String PREFERENCE_ALIGNMENT = "preferenceAlignment";
    private static final String PROFILE_COMPLETENESS = "profileCompleteness";
    private static final String PREFERENCE_MATCH = "preferenceMatch";
    private static final String ACTIVITY = "activity";
    private static final String ML_PREDICTION = "mlPrediction";

    /**
     * Get recommendations for a user.
     *
     * @param userId    User ID
     * @param limit     Maximum number of recommendations
     * @param algorithm Algorithm version
     * @return List of recommendations
     */
    @Cacheable(value = CacheConfig.RECOMMENDATIONS_CACHE, key = "#userId + '-' + #limit + '-' + #algorithm")
    @SuppressWarnings("null")
    public RecommendationListResponse getRecommendations(@NonNull UUID userId, Integer limit, String algorithm) {
        int effectiveLimit = limit != null ? Math.min(limit, maxLimit) : defaultLimit;
        String effectiveAlgorithm = algorithm != null ? algorithm : defaultAlgorithm;

        log.info("Getting recommendations for user {} with limit {} and algorithm {}",
                userId, effectiveLimit, effectiveAlgorithm);

        // Check for cached recommendations
        List<Recommendation> cachedRecs = recommendationRepository.findActiveRecommendations(userId, Instant.now());

        if (!cachedRecs.isEmpty() && cachedRecs.size() >= effectiveLimit) {
            log.debug("Using cached recommendations for user {}", userId);
            return buildResponseFromCache(cachedRecs, effectiveLimit);
        }

        // Generate new recommendations
        return self.generateRecommendations(userId, effectiveLimit, effectiveAlgorithm);
    }

    /**
     * Get compatibility score between two users.
     *
     * @param userId       Source user ID
     * @param targetUserId Target user ID
     * @return Score response
     */
    @Cacheable(value = CacheConfig.COMPATIBILITY_SCORES_CACHE, key = "#userId + '-' + #targetUserId")
    @SuppressWarnings("null")
    public ScoreResponse getCompatibilityScore(@NonNull UUID userId, @NonNull UUID targetUserId) {
        log.info("Calculating compatibility score between {} and {}", userId, targetUserId);

        // Get user profiles
        UserProfileDto sourceUser = userServiceClient.getUserById(userId);
        UserProfileDto targetUser = userServiceClient.getUserById(targetUserId);

        // Enrich with activity stats
        sourceUser = preferenceAnalyzerService.enrichWithActivityStats(sourceUser);
        targetUser = preferenceAnalyzerService.enrichWithActivityStats(targetUser);

        // Calculate score
        ScoreFactors factors = scoringService.calculateFactors(sourceUser, targetUser, defaultAlgorithm);
        int score = (int) Math.round(factors.getTotalScore());

        // Build response
        Map<String, Integer> factorMap = new HashMap<>();
        factorMap.put(INTEREST_MATCH, (int) factors.getPreferenceMatch());
        factorMap.put(AGE_COMPATIBILITY, (int) factors.getProfileCompleteness());
        factorMap.put(PREFERENCE_ALIGNMENT, (int) factors.getActivity());

        return ScoreResponse.builder()
                .score(score)
                .factors(factorMap)
                .calculatedAt(Instant.now())
                .build();
    }

    /**
     * Score profiles for match-service (internal API).
     *
     * @param userId       Source user ID
     * @param candidateIds Candidate user IDs
     * @param algorithm    Algorithm version
     * @return Batch score response
     */
    public BatchScoreResponse scoreProfiles(@NonNull UUID userId, @NonNull List<UUID> candidateIds, String algorithm) {
        String effectiveAlgorithm = algorithm != null ? algorithm : defaultAlgorithm;

        log.info("Scoring {} candidates for user {} using algorithm {}",
                candidateIds.size(), userId, effectiveAlgorithm);

        // Get source user profile
        UserProfileDto sourceUser = userServiceClient.getUserById(userId);
        sourceUser = preferenceAnalyzerService.enrichWithActivityStats(sourceUser);

        // Get candidate profiles
        List<UserProfileDto> candidates = userServiceClient.getUsersByIds(candidateIds);
        candidates = candidates.stream()
                .map(preferenceAnalyzerService::enrichWithActivityStats)
                .toList();

        return scoringService.scoreMultiple(sourceUser, candidates, effectiveAlgorithm);
    }

    /**
     * Generate new recommendations for a user.
     */
    @Transactional
    @SuppressWarnings("null")
    public RecommendationListResponse generateRecommendations(@NonNull UUID userId, int limit, String algorithm) {
        log.info("Generating new recommendations for user {}", userId);

        // Get source user profile
        UserProfileDto rawSourceUser = userServiceClient.getUserById(userId);
        UserProfileDto sourceUser = preferenceAnalyzerService.enrichWithActivityStats(rawSourceUser);

        // Get eligible candidates based on source user's preferences
        List<UserProfileDto> candidates = userServiceClient.getCandidates(
                userId,
                sourceUser.getMinAge() != null ? sourceUser.getMinAge() : 18,
                sourceUser.getMaxAge() != null ? sourceUser.getMaxAge() : 100,
                sourceUser.getMaxDistanceKm() != null ? sourceUser.getMaxDistanceKm() : 100,
                null // No exclusions for now
        );

        // Score and sort candidates
        List<ScoredCandidate> scoredCandidates = candidates.stream()
                .map(candidate -> {
                    UserProfileDto enrichedCandidate = preferenceAnalyzerService.enrichWithActivityStats(candidate);
                    ScoreFactors factors = scoringService.calculateFactors(sourceUser, enrichedCandidate, algorithm);
                    int score = (int) Math.round(factors.getTotalScore());
                    String reason = scoringService.generateReason(factors, sourceUser, enrichedCandidate);
                    return new ScoredCandidate(enrichedCandidate, score, factors, reason);
                })
                .sorted((a, b) -> Integer.compare(b.score, a.score))
                .limit(limit)
                .toList();

        // Save recommendations to database
        Instant expiresAt = Instant.now().plus(cacheTtlHours, ChronoUnit.HOURS);

        // Clear old recommendations first
        recommendationRepository.deleteByUserId(userId);

        List<Recommendation> savedRecs = scoredCandidates.stream()
                .map(scored -> {
                    Recommendation rec = Recommendation.builder()
                            .userId(userId)
                            .recommendedUserId(scored.profile.getId())
                            .score(BigDecimal.valueOf(scored.score))
                            .algorithmVersion(algorithm)
                            .factors(convertFactorsToMap(scored.factors))
                            .expiresAt(expiresAt)
                            .build();
                    return recommendationRepository.save(rec);
                })
                .toList();

        // Build response
        List<RecommendationResponse> recommendations = new ArrayList<>();
        for (int i = 0; i < savedRecs.size(); i++) {
            ScoredCandidate scored = scoredCandidates.get(i);
            Recommendation rec = savedRecs.get(i);

            RecommendationResponse response = recommendationMapper.toResponse(
                    rec, scored.profile, scored.factors, scored.reason);
            recommendations.add(response);
        }

        return RecommendationListResponse.builder()
                .recommendations(recommendations)
                .total(recommendations.size())
                .limit(limit)
                .offset(0)
                .hasMore(candidates.size() > limit)
                .generatedAt(Instant.now())
                .build();
    }

    /**
     * Refresh recommendations for a user (invalidate cache).
     */
    @CacheEvict(value = CacheConfig.RECOMMENDATIONS_CACHE, allEntries = true)
    @Transactional
    public void refreshRecommendations(@NonNull UUID userId) {
        log.info("Refreshing recommendations for user {}", userId);
        recommendationRepository.deleteByUserId(userId);
    }

    /**
     * Clean up expired recommendations.
     */
    @Transactional
    public int cleanupExpiredRecommendations() {
        int deleted = recommendationRepository.deleteExpiredRecommendations(Instant.now());
        log.info("Cleaned up {} expired recommendations", deleted);
        return deleted;
    }

    /**
     * Build response from cached recommendations.
     */
    private RecommendationListResponse buildResponseFromCache(@NonNull List<Recommendation> cachedRecs, int limit) {
        List<UUID> userIds = cachedRecs.stream()
                .limit(limit)
                .map(Recommendation::getRecommendedUserId)
                .toList();

        List<UserProfileDto> users = userServiceClient.getUsersByIds(userIds);
        Map<UUID, UserProfileDto> userMap = users.stream()
                .collect(Collectors.toMap(UserProfileDto::getId, u -> u));

        List<RecommendationResponse> recommendations = cachedRecs.stream()
                .limit(limit)
                .map(rec -> {
                    UserProfileDto user = userMap.get(rec.getRecommendedUserId());
                    Map<String, Object> factorsMap = rec.getFactors();
                    if (factorsMap == null) {
                        factorsMap = new java.util.HashMap<>();
                    }
                    ScoreFactors factors = convertMapToFactors(factorsMap);
                    String reason = user != null ? scoringService.generateReason(factors, null, user)
                            : "Recommended based on your preferences";
                    return recommendationMapper.toResponse(rec, user, factors, reason);
                })
                .toList();

        return RecommendationListResponse.builder()
                .recommendations(recommendations)
                .total(cachedRecs.size())
                .limit(limit)
                .offset(0)
                .hasMore(cachedRecs.size() > limit)
                .generatedAt(cachedRecs.get(0).getCreatedAt())
                .build();
    }

    /**
     * Convert ScoreFactors to Map for storage.
     */
    private Map<String, Object> convertFactorsToMap(@NonNull ScoreFactors factors) {
        Map<String, Object> map = new HashMap<>();
        map.put(PROFILE_COMPLETENESS, factors.getProfileCompleteness());
        map.put(PREFERENCE_MATCH, factors.getPreferenceMatch());
        map.put(ACTIVITY, factors.getActivity());
        map.put(ML_PREDICTION, factors.getMlPrediction());
        map.put(INTEREST_MATCH, factors.getInterestMatch());
        map.put(AGE_COMPATIBILITY, factors.getAgeCompatibility());
        map.put(PREFERENCE_ALIGNMENT, factors.getPreferenceAlignment());
        return map;
    }

    /**
     * Convert Map back to ScoreFactors.
     */
    private ScoreFactors convertMapToFactors(@NonNull Map<String, Object> map) {
        return ScoreFactors.builder()
                .profileCompleteness(getDouble(map, PROFILE_COMPLETENESS))
                .preferenceMatch(getDouble(map, PREFERENCE_MATCH))
                .activity(getDouble(map, ACTIVITY))
                .mlPrediction(getDouble(map, ML_PREDICTION))
                .interestMatch((String) map.get(INTEREST_MATCH))
                .ageCompatibility((String) map.get(AGE_COMPATIBILITY))
                .preferenceAlignment((String) map.get(PREFERENCE_ALIGNMENT))
                .build();
    }

    private double getDouble(Map<String, Object> map, String key) {
        Object value = map.get(key);
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        return 0.0;
    }

    /**
     * Internal class for scored candidate.
     */
    private record ScoredCandidate(UserProfileDto profile, int score, ScoreFactors factors, String reason) {
    }
}
