package com.dating.match.model;

import com.dating.common.constant.SwipeType;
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
 * Swipe entity - represents a user's swipe action on another user.
 * Maps to the 'swipes' table in the database.
 *
 * <p><b>Design:</b> Uses SwipeType enum for type safety (LIKE, PASS, SUPER_LIKE).</p>
 * <p><b>Performance:</b> Heavily indexed for fast feed generation and match detection.</p>
 * <p><b>Data Integrity:</b> Unique constraint prevents duplicate swipes on same user.</p>
 */
@Entity
@Table(name = "swipes", indexes = {
    @Index(name = "idx_swipes_user_id", columnList = "user_id"),
    @Index(name = "idx_swipes_target_user_id", columnList = "target_user_id"),
    @Index(name = "idx_swipes_user_created", columnList = "user_id, created_at"),
    @Index(name = "idx_swipes_created_at", columnList = "created_at"),
    @Index(name = "idx_swipes_action", columnList = "action"),
    @Index(name = "idx_swipes_user_action", columnList = "user_id, action")
}, uniqueConstraints = {
    @UniqueConstraint(name = "uk_swipes_user_target", columnNames = {"user_id", "target_user_id"})
})
@Data
@NoArgsConstructor(access = AccessLevel.PROTECTED)  // JPA requirement
@AllArgsConstructor(access = AccessLevel.PRIVATE)   // For builder only
@Builder
public class Swipe {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /**
     * ID of the user who performed the swipe.
     */
    @Column(name = "user_id", nullable = false)
    @NotNull(message = "User ID is required")
    private UUID userId;

    /**
     * ID of the user who was swiped on.
     */
    @Column(name = "target_user_id", nullable = false)
    @NotNull(message = "Target user ID is required")
    private UUID targetUserId;

    /**
     * Type of swipe action - LIKE, PASS, or SUPER_LIKE.
     * Uses enum for type safety and business logic.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "action", nullable = false, length = 20)
    @NotNull(message = "Swipe action is required")
    private SwipeType action;

    /**
     * Timestamp when the swipe was performed.
     */
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    /**
     * Check if this swipe is a like (including super like).
     *
     * @return true if action is LIKE or SUPER_LIKE
     */
    public boolean isLike() {
        return action != null && action.isPositive();
    }

    /**
     * Check if this swipe is a pass.
     *
     * @return true if action is PASS
     */
    public boolean isPass() {
        return action == SwipeType.PASS;
    }

    /**
     * Check if this swipe is a super like.
     *
     * @return true if action is SUPER_LIKE
     */
    public boolean isSuperLike() {
        return action != null && action.isSuperLike();
    }

    /**
     * Check if this swipe can result in a match.
     *
     * @return true if action can lead to a match
     */
    public boolean canMatch() {
        return action != null && action.canMatch();
    }
}
