package com.dating.match.service;

import com.dating.common.exception.MatchNotFoundException;
import com.dating.match.client.UserServiceClient;
import com.dating.match.config.CacheConfig;
import com.dating.match.dto.response.MatchDetailResponse;
import com.dating.match.dto.response.MatchListResponse;
import com.dating.match.dto.response.MatchResponse;
import com.dating.match.event.MatchEventPublisher;
import com.dating.match.exception.UnauthorizedMatchAccessException;
import com.dating.match.model.Match;
import com.dating.match.repository.MatchRepository;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Service for match management operations.
 */
@Service
public class MatchService {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(MatchService.class);

    private final MatchRepository matchRepository;
    private final UserServiceClient userServiceClient;
    private final MatchEventPublisher eventPublisher;

    public MatchService(MatchRepository matchRepository,
            UserServiceClient userServiceClient,
            MatchEventPublisher eventPublisher) {
        this.matchRepository = matchRepository;
        this.userServiceClient = userServiceClient;
        this.eventPublisher = eventPublisher;
    }

    /**
     * Get all active matches for a user.
     *
     * @param userId User ID
     * @param limit  Page size
     * @param offset Page offset
     * @return List of matches
     */
    @Cacheable(value = CacheConfig.MATCHES_CACHE, key = "#userId + '_' + #limit + '_' + #offset")
    @Transactional(readOnly = true)
    @SuppressWarnings("null")
    public MatchListResponse getMatches(@NonNull UUID userId, int limit, int offset) {
        log.debug("Getting matches for user {} with limit {} and offset {}", userId, limit, offset);

        int page = offset / limit;
        Page<Match> matchPage = matchRepository.findActiveMatchesByUserId(
                userId, PageRequest.of(page, limit));

        List<MatchResponse> matches = matchPage.getContent().stream()
                .map(match -> mapToMatchResponse(match, userId))
                .toList();

        long total = matchPage.getTotalElements();

        return new MatchListResponse(matches, total, limit, offset, matchPage.hasNext());
    }

    /**
     * Get match details.
     *
     * @param matchId Match ID
     * @param userId  User ID (for authorization)
     * @return Match details
     */
    @Cacheable(value = CacheConfig.MATCH_DETAILS_CACHE, key = "#matchId")
    @Transactional(readOnly = true)
    @SuppressWarnings("null")
    public MatchDetailResponse getMatchDetails(@NonNull UUID matchId, @NonNull UUID userId) {
        log.debug("Getting match details for {} by user {}", matchId, userId);

        Match match = matchRepository.findById(matchId)
                .orElseThrow(() -> new MatchNotFoundException("Match not found: " + matchId));

        // Verify user is part of the match
        if (!match.involvesUser(userId)) {
            throw new UnauthorizedMatchAccessException("You are not part of this match");
        }

        return mapToMatchDetailResponse(match);
    }

    /**
     * Unmatch (end a match).
     *
     * @param matchId Match ID
     * @param userId  User ID (for authorization)
     */
    @CacheEvict(value = { CacheConfig.MATCHES_CACHE, CacheConfig.MATCH_DETAILS_CACHE }, allEntries = true)
    @Transactional
    @SuppressWarnings("null")
    public void unmatch(@NonNull UUID matchId, @NonNull UUID userId) {
        log.debug("Unmatching {} by user {}", matchId, userId);

        Match match = matchRepository.findByIdAndUserId(matchId, userId)
                .orElseThrow(() -> new MatchNotFoundException("Match not found or you are not part of it"));

        if (!match.isActive()) {
            throw new IllegalStateException("Match is already ended");
        }

        // Soft delete - set ended_at
        match.setEndedAt(Instant.now());
        matchRepository.save(match);

        log.info("Match {} ended by user {}", matchId, userId);

        // Publish match ended event
        eventPublisher.publishMatchEnded(match, userId);
    }

    /**
     * Map Match entity to MatchResponse DTO.
     */
    @SuppressWarnings("null")
    private MatchResponse mapToMatchResponse(@NonNull Match match, @NonNull UUID currentUserId) {
        UUID otherUserId = match.getOtherUserId(currentUserId);

        // Get other user's info
        MatchResponse.MatchedUserInfo userInfo = getMatchedUserInfo(otherUserId);

        return new MatchResponse(match.getId(), userInfo, match.getMatchedAt());
    }

    /**
     * Get matched user info.
     */
    private MatchResponse.MatchedUserInfo getMatchedUserInfo(@NonNull UUID userId) {
        try {
            var user = userServiceClient.getUserById(userId);
            String firstName = user.firstName() != null ? user.firstName() : "";
            String lastName = user.lastName() != null ? user.lastName() : "";
            String name = (firstName + " " + lastName).trim();
            if (name.isEmpty()) {
                name = user.username();
            }

            return new MatchResponse.MatchedUserInfo(
                    user.id(),
                    name,
                    user.profilePictureUrl(),
                    null, // Last message would come from chat-service
                    null,
                    0);
        } catch (Exception e) {
            log.warn("Failed to get user info for {}: {}", userId, e.getMessage());
            return new MatchResponse.MatchedUserInfo(
                    userId, "Unknown User", null, null, null, 0);
        }
    }

    /**
     * Map Match entity to MatchDetailResponse DTO.
     */
    @SuppressWarnings("null")
    private MatchDetailResponse mapToMatchDetailResponse(@NonNull Match match) {
        var user1Info = getUserInfo(match.getUser1Id());
        var user2Info = getUserInfo(match.getUser2Id());

        BigDecimal score = match.getMatchScore() != null ? match.getMatchScore().getScore() : BigDecimal.ZERO;

        Map<String, Object> factors = match.getMatchScore() != null ? match.getMatchScore().getFactors()
                : new HashMap<>();

        return new MatchDetailResponse(
                match.getId(),
                user1Info,
                user2Info,
                score,
                factors,
                match.getMatchedAt());
    }

    /**
     * Get basic user info for match details.
     */
    private MatchDetailResponse.UserInfo getUserInfo(@NonNull UUID userId) {
        try {
            var user = userServiceClient.getUserById(userId);
            String firstName = user.firstName() != null ? user.firstName() : "";
            String lastName = user.lastName() != null ? user.lastName() : "";
            String name = (firstName + " " + lastName).trim();
            if (name.isEmpty()) {
                name = user.username();
            }
            return new MatchDetailResponse.UserInfo(user.id(), name);
        } catch (Exception e) {
            log.warn("Failed to get user info for {}: {}", userId, e.getMessage());
            return new MatchDetailResponse.UserInfo(userId, "Unknown User");
        }
    }
}
