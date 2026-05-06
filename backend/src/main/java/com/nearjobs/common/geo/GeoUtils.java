package com.nearjobs.common.geo;

import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.PrecisionModel;

/**
 * Utility helpers for converting between {@link GeoPoint} (API DTO) and
 * JTS {@link Point} values stored in {@code GEOGRAPHY(POINT, 4326)} columns.
 *
 * <p>SRID {@code 4326} (WGS-84) is forced on every produced geometry so
 * Hibernate Spatial round-trips correctly through PostGIS.
 */
public final class GeoUtils {

    public static final int SRID_WGS84 = 4326;
    private static final GeometryFactory GF = new GeometryFactory(new PrecisionModel(), SRID_WGS84);

    private GeoUtils() {}

    /** Convert a {@link GeoPoint} into a JTS {@link Point} in WGS-84. */
    public static Point toPoint(final GeoPoint geo) {
        if (geo == null) return null;
        return toPoint(geo.latitude(), geo.longitude());
    }

    /** Convert raw lat/lng into a JTS {@link Point} in WGS-84. */
    public static Point toPoint(final double lat, final double lng) {
        // PostGIS expects (longitude, latitude) order in geometries.
        final Point p = GF.createPoint(new Coordinate(lng, lat));
        p.setSRID(SRID_WGS84);
        return p;
    }

    /** Convert a JTS {@link Point} back into the API-facing {@link GeoPoint}. */
    public static GeoPoint fromPoint(final Point point) {
        if (point == null) return null;
        return new GeoPoint(point.getY(), point.getX());
    }

    /**
     * Great-circle distance between two points using the haversine formula,
     * returned in kilometres. Useful for in-memory ranking when the DB hasn't
     * computed a distance column.
     */
    public static double haversineKm(final double lat1, final double lng1,
                                     final double lat2, final double lng2) {
        final double earthRadiusKm = 6371.0088;
        final double dLat = Math.toRadians(lat2 - lat1);
        final double dLng = Math.toRadians(lng2 - lng1);
        final double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        final double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return earthRadiusKm * c;
    }
}
