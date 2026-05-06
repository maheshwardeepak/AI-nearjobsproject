package com.nearjobs.job.service;

import org.locationtech.jts.geom.Point;

import java.util.UUID;

/**
 * Pluggable lookup of a jobseeker's current location, used by {@link JobService}
 * to attach a {@code distanceMeters} field to single-job reads. Defined in the
 * job module so the user module is the side that depends downward; the user
 * module supplies the implementation.
 */
public interface JobseekerLocationLookup {
    /** Return the jobseeker's current location point, or {@code null} if unset/unknown. */
    Point findCurrentLocation(UUID userId);
}
