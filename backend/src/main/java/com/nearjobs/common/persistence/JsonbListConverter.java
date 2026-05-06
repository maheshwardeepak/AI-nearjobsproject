package com.nearjobs.common.persistence;

/**
 * Marker placeholder kept for backward compatibility. See
 * {@link JsonbConverter} — the canonical mapping uses
 * {@code @JdbcTypeCode(SqlTypes.JSON)} on the field directly.
 */
public final class JsonbListConverter {
    private JsonbListConverter() {}
}
