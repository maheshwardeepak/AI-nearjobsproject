package com.nearjobs.common.geo;

import org.junit.jupiter.api.Test;
import org.locationtech.jts.geom.Point;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GeoUtilsTest {

    @Test
    void toPointPreservesLatLngAndSrid() {
        final Point p = GeoUtils.toPoint(19.0760, 72.8777); // Mumbai
        assertThat(p).isNotNull();
        assertThat(p.getY()).isEqualTo(19.0760);
        assertThat(p.getX()).isEqualTo(72.8777);
        assertThat(p.getSRID()).isEqualTo(4326);
    }

    @Test
    void roundTripGeoPoint() {
        final GeoPoint in = new GeoPoint(12.9716, 77.5946); // Bangalore
        final GeoPoint out = GeoUtils.fromPoint(GeoUtils.toPoint(in));
        assertThat(out.latitude()).isEqualTo(in.latitude());
        assertThat(out.longitude()).isEqualTo(in.longitude());
    }

    @Test
    void haversineKmIsApproximatelyCorrect() {
        // Mumbai (19.0760, 72.8777) to Pune (18.5204, 73.8567) is roughly 120 km.
        final double km = GeoUtils.haversineKm(19.0760, 72.8777, 18.5204, 73.8567);
        assertThat(km).isBetween(115.0, 125.0);
    }

    @Test
    void geoPointFactoryRejectsOutOfRange() {
        assertThatThrownBy(() -> GeoPoint.of(95.0, 0.0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> GeoPoint.of(0.0, 200.0)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void nullPointRoundTrip() {
        assertThat(GeoUtils.toPoint(null)).isNull();
        assertThat(GeoUtils.fromPoint(null)).isNull();
    }
}
