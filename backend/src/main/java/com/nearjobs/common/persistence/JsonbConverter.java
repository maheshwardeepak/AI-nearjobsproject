package com.nearjobs.common.persistence;

/**
 * Marker placeholder. We previously held an {@code AttributeConverter} here,
 * but switched to Hibernate 6's built-in {@code @JdbcTypeCode(SqlTypes.JSON)}
 * because it is the only mechanism that correctly negotiates the
 * {@code text → jsonb} cast on PostgreSQL while still working with H2 in
 * PostgreSQL-compat mode for unit tests.
 *
 * <p>This class is intentionally empty; it remains so existing references
 * resolve while the migration to {@code @JdbcTypeCode} completes. New code
 * should annotate the field directly:
 *
 * <pre>{@code
 * @JdbcTypeCode(SqlTypes.JSON)
 * @Column(columnDefinition = "jsonb")
 * private Map<String, Object> payload;
 * }</pre>
 */
public final class JsonbConverter {
    private JsonbConverter() {}
}
