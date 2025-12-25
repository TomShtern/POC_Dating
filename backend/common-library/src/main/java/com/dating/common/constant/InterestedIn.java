package com.dating.common.constant;

/**
 * Enumeration of gender preferences for matching.
 * Defines which genders a user is interested in seeing in their feed.
 */
public enum InterestedIn {

    /**
     * Interested in male profiles only.
     */
    MEN("Men"),

    /**
     * Interested in female profiles only.
     */
    WOMEN("Women"),

    /**
     * Interested in all genders.
     */
    EVERYONE("Everyone");

    private final String displayName;

    InterestedIn(String displayName) {
        this.displayName = displayName;
    }

    /**
     * Get the display name for UI purposes.
     *
     * @return Display name
     */
    public String getDisplayName() {
        return displayName;
    }

    /**
     * Check if this preference includes a specific gender.
     *
     * @param gender Gender to check
     * @return true if this preference includes the given gender
     */
    public boolean matches(Gender gender) {
        if (gender == null) {
            return false;
        }

        switch (this) {
            case MEN:
                return gender == Gender.MALE;
            case WOMEN:
                return gender == Gender.FEMALE;
            case EVERYONE:
                return true;
            default:
                return false;
        }
    }

    /**
     * Get a recommendation for compatible preference.
     *
     * @param userGender The user's own gender
     * @return Suggested interested-in preference
     */
    public static InterestedIn getDefaultFor(Gender userGender) {
        if (userGender == null) {
            return EVERYONE;
        }

        // Default to opposite gender (can be changed by user)
        switch (userGender) {
            case MALE:
                return WOMEN;
            case FEMALE:
                return MEN;
            default:
                return EVERYONE;
        }
    }
}
