package com.dating.common.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * Location value object representing geographical coordinates and address.
 * This is an embeddable component that can be used in entities.
 *
 * <p>Includes distance calculation using the Haversine formula.</p>
 */
@Embeddable
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Location implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * Earth's radius in kilometers for distance calculations.
     */
    private static final double EARTH_RADIUS_KM = 6371.0;

    /**
     * Latitude coordinate in decimal degrees.
     * Range: -90 (South Pole) to +90 (North Pole).
     */
    @Column(name = "latitude")
    @DecimalMin(value = "-90.0", message = "Latitude must be >= -90")
    @DecimalMax(value = "90.0", message = "Latitude must be <= 90")
    private Double latitude;

    /**
     * Longitude coordinate in decimal degrees.
     * Range: -180 (West) to +180 (East).
     */
    @Column(name = "longitude")
    @DecimalMin(value = "-180.0", message = "Longitude must be >= -180")
    @DecimalMax(value = "180.0", message = "Longitude must be <= 180")
    private Double longitude;

    /**
     * City name.
     */
    @Column(name = "city", length = 100)
    @Size(max = 100, message = "City name must not exceed 100 characters")
    private String city;

    /**
     * Country name.
     */
    @Column(name = "country", length = 100)
    @Size(max = 100, message = "Country name must not exceed 100 characters")
    private String country;

    /**
     * Check if this location has valid coordinates.
     *
     * @return true if both latitude and longitude are present
     */
    public boolean hasCoordinates() {
        return latitude != null && longitude != null;
    }

    /**
     * Calculate the distance to another location using the Haversine formula.
     *
     * <p>The Haversine formula calculates the great-circle distance between two points
     * on a sphere given their longitudes and latitudes.</p>
     *
     * @param other The other location
     * @return Distance in kilometers
     * @throws IllegalArgumentException if either location doesn't have coordinates
     */
    public double distanceTo(Location other) {
        if (!this.hasCoordinates()) {
            throw new IllegalArgumentException("Current location does not have coordinates");
        }
        if (other == null || !other.hasCoordinates()) {
            throw new IllegalArgumentException("Other location does not have coordinates");
        }

        double lat1Rad = Math.toRadians(this.latitude);
        double lat2Rad = Math.toRadians(other.latitude);
        double deltaLatRad = Math.toRadians(other.latitude - this.latitude);
        double deltaLonRad = Math.toRadians(other.longitude - this.longitude);

        double a = Math.sin(deltaLatRad / 2) * Math.sin(deltaLatRad / 2)
                + Math.cos(lat1Rad) * Math.cos(lat2Rad)
                * Math.sin(deltaLonRad / 2) * Math.sin(deltaLonRad / 2);

        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));

        return EARTH_RADIUS_KM * c;
    }

    /**
     * Calculate distance in miles instead of kilometers.
     *
     * @param other The other location
     * @return Distance in miles
     */
    public double distanceToInMiles(Location other) {
        return distanceTo(other) * 0.621371; // Convert km to miles
    }

    /**
     * Check if another location is within a certain distance.
     *
     * @param other The other location
     * @param maxDistanceKm Maximum distance in kilometers
     * @return true if within range
     */
    public boolean isWithinRange(Location other, double maxDistanceKm) {
        if (!this.hasCoordinates() || other == null || !other.hasCoordinates()) {
            return false;
        }
        return distanceTo(other) <= maxDistanceKm;
    }

    /**
     * Get a formatted address string.
     *
     * @return Formatted address (e.g., "New York, United States")
     */
    public String getFormattedAddress() {
        if (city != null && country != null) {
            return city + ", " + country;
        } else if (city != null) {
            return city;
        } else if (country != null) {
            return country;
        }
        return "Unknown location";
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        if (city != null) {
            sb.append(city);
        }
        if (country != null) {
            if (sb.length() > 0) {
                sb.append(", ");
            }
            sb.append(country);
        }
        if (hasCoordinates()) {
            if (sb.length() > 0) {
                sb.append(" ");
            }
            sb.append(String.format("(%.4f, %.4f)", latitude, longitude));
        }
        return sb.length() > 0 ? sb.toString() : "Unknown location";
    }
}
