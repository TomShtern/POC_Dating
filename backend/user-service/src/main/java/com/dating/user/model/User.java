package com.dating.user.model;

import com.dating.common.constant.Gender;
import com.dating.common.constant.UserStatus;
import com.dating.common.model.Location;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * User entity - represents a user profile in the dating application.
 * Maps to the 'users' table in the database.
 *
 * <p><b>Security:</b> passwordHash is excluded from JSON serialization and must never be exposed via DTOs.</p>
 * <p><b>Performance:</b> Uses enums for status and gender to ensure type safety and database consistency.</p>
 * <p><b>Domain Design:</b> Uses composition via @Embeddable Location instead of primitive fields.</p>
 */
@Entity
@Table(name = "users", indexes = {
    @Index(name = "idx_users_email", columnList = "email"),
    @Index(name = "idx_users_username", columnList = "username"),
    @Index(name = "idx_users_status", columnList = "status"),
    @Index(name = "idx_users_created_at", columnList = "created_at")
})
@Data
@NoArgsConstructor(access = AccessLevel.PROTECTED)  // JPA requirement - prevent direct instantiation
@AllArgsConstructor(access = AccessLevel.PRIVATE)   // For builder only
@Builder
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true, length = 255)
    @NotBlank(message = "Email is required")
    @Email(message = "Email must be valid")
    @Size(max = 255, message = "Email must not exceed 255 characters")
    private String email;

    @Column(nullable = false, unique = true, length = 50)
    @NotBlank(message = "Username is required")
    @Size(min = 3, max = 50, message = "Username must be between 3 and 50 characters")
    private String username;

    /**
     * BCrypt hashed password.
     * <b>CRITICAL:</b> This field must NEVER be serialized or exposed via DTOs.
     */
    @Column(name = "password_hash", nullable = false, length = 255)
    @NotBlank(message = "Password hash is required")
    @JsonIgnore  // Exclude from JSON serialization
    private String passwordHash;

    @Column(name = "first_name", length = 100)
    @Size(max = 100, message = "First name must not exceed 100 characters")
    private String firstName;

    @Column(name = "last_name", length = 100)
    @Size(max = 100, message = "Last name must not exceed 100 characters")
    private String lastName;

    @Column(name = "date_of_birth")
    @Past(message = "Date of birth must be in the past")
    private LocalDate dateOfBirth;

    /**
     * User's gender - stored as enum for type safety.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "gender", length = 20)
    private Gender gender;

    @Column(columnDefinition = "TEXT")
    @Size(max = 5000, message = "Bio must not exceed 5000 characters")
    private String bio;

    @Column(name = "profile_picture_url", length = 500)
    @Size(max = 500, message = "Profile picture URL must not exceed 500 characters")
    private String profilePictureUrl;

    /**
     * Embedded location value object containing coordinates and address.
     * Provides distance calculation methods via Haversine formula.
     */
    @Embedded
    @Builder.Default
    private Location location = new Location();

    /**
     * User account status - stored as enum for type safety and consistency.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private UserStatus status = UserStatus.ACTIVE;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private Instant updatedAt;

    @Column(name = "last_login")
    private Instant lastLoginAt;

    /**
     * One-to-one relationship with user preferences.
     * Uses LAZY loading to avoid N+1 queries.
     */
    @OneToOne(mappedBy = "user", cascade = CascadeType.ALL, fetch = FetchType.LAZY, orphanRemoval = true)
    @JsonIgnore  // Exclude from JSON to prevent circular references
    private UserPreference preference;

    /**
     * Check if user account is active and can access the application.
     *
     * @return true if status is ACTIVE
     */
    public boolean isActive() {
        return status == UserStatus.ACTIVE;
    }

    /**
     * Check if user has a complete profile (all required fields filled).
     *
     * @return true if profile is complete
     */
    public boolean hasCompleteProfile() {
        return firstName != null && !firstName.isBlank()
                && lastName != null && !lastName.isBlank()
                && dateOfBirth != null
                && gender != null
                && bio != null && !bio.isBlank()
                && profilePictureUrl != null && !profilePictureUrl.isBlank()
                && location != null && location.hasCoordinates();
    }

    /**
     * Calculate age from date of birth.
     *
     * @return Age in years, or null if date of birth is not set
     */
    public Integer getAge() {
        if (dateOfBirth == null) {
            return null;
        }
        return LocalDate.now().getYear() - dateOfBirth.getYear();
    }
}
