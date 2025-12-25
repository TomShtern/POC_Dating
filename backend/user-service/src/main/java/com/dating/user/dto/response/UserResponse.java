package com.dating.user.dto.response;

import com.dating.common.constant.Gender;
import com.dating.common.constant.UserStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Response DTO for user profile data.
 * Includes basic profile information and location/preference data for matching.
 *
 * <p><b>Security:</b> Does NOT include passwordHash or other sensitive data.</p>
 * <p><b>Design:</b> Uses enums for type safety (Gender, UserStatus).</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserResponse {

    private UUID id;
    private String email;
    private String username;
    private String firstName;
    private String lastName;
    private LocalDate dateOfBirth;
    private Integer age;

    /**
     * Gender enum - MALE, FEMALE, OTHER.
     * Serialized as string in JSON.
     */
    private Gender gender;

    private String bio;
    private String profilePictureUrl;

    /**
     * User account status enum - ACTIVE, SUSPENDED, DELETED.
     * Serialized as string in JSON.
     */
    private UserStatus status;

    // Location information (nullable for users who haven't set location)
    private String city;
    private String country;
    private Double latitude;
    private Double longitude;

    /**
     * Formatted address string (e.g., "New York, United States").
     */
    private String formattedAddress;

    // Preferences (from UserPreference)
    private Integer minAge;
    private Integer maxAge;
    private Integer maxDistanceKm;
    private String interestedIn;
    private List<String> interests;

    // Metadata
    private Instant createdAt;
    private Instant updatedAt;
    private Instant lastLogin;

    /**
     * Check if user has a complete profile.
     *
     * @return true if all required fields are filled
     */
    public boolean isProfileComplete() {
        return firstName != null && !firstName.isBlank()
                && lastName != null && !lastName.isBlank()
                && dateOfBirth != null
                && gender != null
                && bio != null && !bio.isBlank()
                && profilePictureUrl != null && !profilePictureUrl.isBlank()
                && latitude != null && longitude != null;
    }
}
