package com.nearjobs.common.persistence;

/**
 * Marker type used in entity declarations to make it visually obvious that a
 * field maps to a Postgres {@code TEXT[]} column. The actual mapping is done
 * via Hibernate's {@code @JdbcTypeCode(SqlTypes.ARRAY)} on the field along
 * with {@code @Column(columnDefinition = "text[]")}.
 *
 * <p>This holder class exists purely so the package isn't empty and so
 * future custom user-types (e.g. trigram-similarity) have an obvious home.
 */
public final class StringArrayType {
    private StringArrayType() {}
}
