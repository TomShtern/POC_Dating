package com.dating.user.model;

import com.dating.common.constant.InterestedIn;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.UUID;

/**
 * UserPreference entity - stores user matching preferences.
 * Maps to the 'user_preferences' table in the database.
 *
 * <p><b>Design:</b> Uses enums for type-safe preferences and validation constraints.</p>
 * <p><b>Performance:</b> Lazy loading on user relationship to prevent N+1 queries.</p>
 */
@Entity
@Table(name = "user_preferences", indexes = {
    @Index(name = "idx_user_preferences_user_id", columnList = "user_id")
})
@Data
@NoArgsConstructor(access = AccessLevel.PROTECTED)  // JPA requirement
@AllArgsConstructor(access = AccessLevel.PRIVATE)   // For builder only
@Builder
public class UserPreference {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /**
     * Back-reference to the user who owns these preferences.
     * Uses LAZY loading and is excluded from JSON to prevent circular references.
     */
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    @NotNull(message = "User is required")
    @JsonIgnore  // Prevent circular reference in JSON serialization
    private User user;

    /**
     * Minimum age preference for potential matches.
     */
    @Column(name = "min_age")
    @Min(value = 18, message = "Minimum age must be at least 18")
    @Max(value = 120, message = "Minimum age must not exceed 120")
    @Builder.Default
    private Integer minAge = 18;

    /**
     * Maximum age preference for potential matches.
     */
    @Column(name = "max_age")
    @Min(value = 18, message = "Maximum age must be at least 18")
    @Max(value = 120, message = "Maximum age must not exceed 120")
    @Builder.Default
    private Integer maxAge = 99;

    /**
     * Maximum distance in kilometers for potential matches.
     */
    @Column(name = "max_distance_km")
    @Min(value = 1, message = "Maximum distance must be at least 1 km")
    @Max(value = 10000, message = "Maximum distance must not exceed 10000 km")
    @Builder.Default
    private Integer maxDistanceKm = 50;

    /**
     * Gender preference - which genders the user is interested in seeing.
     * Stored as enum for type safety and consistency.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "interested_in", nullable = false, length = 20)
    @NotNull(message = "Interested in preference is required")
    @Builder.Default
    private InterestedIn interestedIn = InterestedIn.EVERYONE;

    /**
     * User's interests/hobbies for matching purposes.
     * Stored as PostgreSQL text array.
     */
    @Column(name = "interests", columnDefinition = "TEXT[]")
    private String[] interests;

    /**
     * Whether push notifications are enabled for this user.
     */
    @Column(name = "notification_enabled")
    @NotNull(message = "Notification preference is required")
    @Builder.Default
    private Boolean notificationEnabled = true;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private Instant updatedAt;

    /**
     * Validate that age range is logical (min <= max).
     *
     * @return true if age range is valid
     */
    public boolean isAgeRangeValid() {
        if (minAge == null || maxAge == null) {
            return false;
        }
        return minAge <= maxAge;
    }

    /**
     * Get the number of interests specified.
     *
     * @return Interest count
     */
    public int getInterestCount() {
        return interests != null ? interests.length : 0;
    }

    /**
     * Check if user has specified any interests.
     *
     * @return true if interests are not empty
     */
    public boolean hasInterests() {
        return interests != null && interests.length > 0;
    }
}
