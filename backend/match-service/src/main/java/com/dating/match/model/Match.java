package com.dating.match.model;

import com.dating.common.constant.MatchStatus;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

/**
 * Match entity - represents a mutual match between two users.
 * Maps to the 'matches' table in the database.
 *
 * <p><b>Design:</b> Uses MatchStatus enum for type safety instead of nullable endedAt.</p>
 * <p><b>Performance:</b> Composite indexes on user IDs and timestamp for fast matching queries.</p>
 * <p><b>Data Integrity:</b> Unique constraint ensures no duplicate matches between users.</p>
 */
@Entity
@Table(name = "matches", indexes = {
    @Index(name = "idx_matches_user1_id", columnList = "user1_id"),
    @Index(name = "idx_matches_user2_id", columnList = "user2_id"),
    @Index(name = "idx_matches_status", columnList = "status"),
    @Index(name = "idx_matches_matched_at", columnList = "matched_at"),
    @Index(name = "idx_matches_user1_matched", columnList = "user1_id, matched_at"),
    @Index(name = "idx_matches_user2_matched", columnList = "user2_id, matched_at"),
    @Index(name = "idx_matches_user1_status", columnList = "user1_id, status")
}, uniqueConstraints = {
    @UniqueConstraint(name = "uk_matches_user_pair", columnNames = {"user1_id", "user2_id"})
})
@Data
@NoArgsConstructor(access = AccessLevel.PROTECTED)  // JPA requirement
@AllArgsConstructor(access = AccessLevel.PRIVATE)   // For builder only
@Builder
public class Match {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /**
     * First user in the match.
     */
    @Column(name = "user1_id", nullable = false)
    @NotNull(message = "User 1 ID is required")
    private UUID user1Id;

    /**
     * Second user in the match.
     */
    @Column(name = "user2_id", nullable = false)
    @NotNull(message = "User 2 ID is required")
    private UUID user2Id;

    /**
     * Match status - ACTIVE or ENDED.
     * Uses enum for type safety and clearer intent than nullable endedAt.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @NotNull(message = "Match status is required")
    @Builder.Default
    private MatchStatus status = MatchStatus.ACTIVE;

    /**
     * Timestamp when the match was created.
     */
    @CreationTimestamp
    @Column(name = "matched_at", nullable = false, updatable = false)
    private Instant matchedAt;

    /**
     * Timestamp when the match ended (if ended).
     * Used for audit purposes and analytics.
     */
    @Column(name = "ended_at")
    private Instant endedAt;

    /**
     * Associated match score (compatibility metrics).
     * Lazy loaded to avoid N+1 queries.
     */
    @OneToOne(mappedBy = "match", cascade = CascadeType.ALL, fetch = FetchType.LAZY, orphanRemoval = true)
    @JsonIgnore  // Exclude from JSON to prevent circular references
    private MatchScore matchScore;

    /**
     * Check if this match is active (not ended).
     *
     * @return true if active
     */
    public boolean isActive() {
        return status == MatchStatus.ACTIVE;
    }

    /**
     * Check if a user is part of this match.
     *
     * @param userId User ID to check
     * @return true if user is part of this match
     */
    public boolean involvesUser(UUID userId) {
        if (userId == null) {
            return false;
        }
        return user1Id.equals(userId) || user2Id.equals(userId);
    }

    /**
     * Get the other user in this match.
     *
     * @param userId Current user's ID
     * @return Other user's ID
     * @throws IllegalArgumentException if userId is not part of this match
     */
    public UUID getOtherUserId(UUID userId) {
        if (userId == null) {
            throw new IllegalArgumentException("User ID cannot be null");
        }
        if (user1Id.equals(userId)) {
            return user2Id;
        } else if (user2Id.equals(userId)) {
            return user1Id;
        } else {
            throw new IllegalArgumentException("User " + userId + " is not part of this match");
        }
    }

    /**
     * End this match.
     * Sets status to ENDED and records the end timestamp.
     */
    public void end() {
        this.status = MatchStatus.ENDED;
        this.endedAt = Instant.now();
    }

    /**
     * Get the duration of this match in days.
     *
     * @return Duration in days, or null if match is still active
     */
    public Long getDurationInDays() {
        if (endedAt == null || matchedAt == null) {
            return null;
        }
        return java.time.Duration.between(matchedAt, endedAt).toDays();
    }
}
