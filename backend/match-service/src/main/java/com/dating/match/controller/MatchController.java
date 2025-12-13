package com.dating.match.controller;

import com.dating.match.dto.response.MatchDetailResponse;
import com.dating.match.dto.response.MatchListResponse;
import com.dating.match.service.MatchService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;
import org.springframework.lang.NonNull;

/**
 * REST Controller for match management operations.
 */
@RestController
@RequestMapping("/api/matches")
public class MatchController {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(MatchController.class);

    private final MatchService matchService;

    public MatchController(MatchService matchService) {
        this.matchService = matchService;
    }

    /**
     * Get all matches for current user.
     *
     * @param userId User ID from X-User-Id header
     * @param limit  Page size (default 20)
     * @param offset Page offset (default 0)
     * @return List of matches
     */
    @GetMapping
    public ResponseEntity<MatchListResponse> getMatches(
            @NonNull @RequestHeader("X-User-Id") UUID userId,
            @RequestParam(defaultValue = "20") int limit,
            @RequestParam(defaultValue = "0") int offset) {
        log.debug("Get matches request from user {}", userId);

        MatchListResponse response = matchService.getMatches(userId, limit, offset);
        return ResponseEntity.ok(response);
    }

    /**
     * Get match details.
     *
     * @param userId  User ID from X-User-Id header
     * @param matchId Match ID
     * @return Match details
     */
    @GetMapping("/{matchId}")
    public ResponseEntity<MatchDetailResponse> getMatchDetails(
            @NonNull @RequestHeader("X-User-Id") UUID userId,
            @NonNull @PathVariable UUID matchId) {
        log.debug("Get match details request for {} from user {}", matchId, userId);

        MatchDetailResponse response = matchService.getMatchDetails(matchId, userId);
        return ResponseEntity.ok(response);
    }

    /**
     * Unmatch (end a match).
     *
     * @param userId  User ID from X-User-Id header
     * @param matchId Match ID
     * @return 204 No Content
     */
    @DeleteMapping("/{matchId}")
    public ResponseEntity<Void> unmatch(
            @NonNull @RequestHeader("X-User-Id") UUID userId,
            @NonNull @PathVariable UUID matchId) {
        log.debug("Unmatch request for {} from user {}", matchId, userId);

        matchService.unmatch(matchId, userId);
        return ResponseEntity.noContent().build();
    }
}
