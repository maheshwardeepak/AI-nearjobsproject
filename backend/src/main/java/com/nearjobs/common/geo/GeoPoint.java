package com.nearjobs.common.geo;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

/**
 * WGS-84 latitude/longitude pair used in API contracts. Bean-validation
 * constraints reject obviously-bad coordinates at the controller boundary.
 */
public record GeoPoint(
        @NotNull
        @DecimalMin(value = "-90.0",  inclusive = true)
        @DecimalMax(value = "90.0",   inclusive = true)
        Double latitude,

        @NotNull
        @DecimalMin(value = "-180.0", inclusive = true)
        @DecimalMax(value = "180.0",  inclusive = true)
        Double longitude
) {

    /** Convenience factory that throws {@link IllegalArgumentException} for invalid bounds. */
    public static GeoPoint of(final double lat, final double lng) {
        if (lat < -90.0 || lat > 90.0) {
            throw new IllegalArgumentException("latitude out of range [-90,90]: " + lat);
        }
        if (lng < -180.0 || lng > 180.0) {
            throw new IllegalArgumentException("longitude out of range [-180,180]: " + lng);
        }
        return new GeoPoint(lat, lng);
    }
}
