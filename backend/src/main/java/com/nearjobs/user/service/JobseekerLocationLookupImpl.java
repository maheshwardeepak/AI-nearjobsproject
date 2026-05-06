package com.nearjobs.user.service;

import com.nearjobs.job.service.JobseekerLocationLookup;
import com.nearjobs.user.repository.JobseekerProfileRepository;
import com.nearjobs.user.repository.UserRepository;
import org.locationtech.jts.geom.Point;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Default implementation of {@link JobseekerLocationLookup}: maps a {@code userId}
 * to the matching jobseeker profile's {@code current_location}. Returns
 * {@code null} for non-jobseeker users or jobseekers without a stored point.
 */
@Component
public class JobseekerLocationLookupImpl implements JobseekerLocationLookup {

    private final JobseekerProfileRepository profiles;
    private final UserRepository users;

    public JobseekerLocationLookupImpl(final JobseekerProfileRepository profiles,
                                       final UserRepository users) {
        this.profiles = profiles;
        this.users = users;
    }

    @Override
    @Transactional(readOnly = true)
    public Point findCurrentLocation(final UUID userId) {
        // Cheap existence check first (avoid a profile lookup for non-seekers).
        return users.findById(userId)
                .filter(u -> u.getRole() != null
                        && u.getRole() == com.nearjobs.user.domain.UserRole.JOBSEEKER)
                .flatMap(u -> profiles.findByUserId(userId))
                .map(p -> p.getCurrentLocation())
                .orElse(null);
    }
}
