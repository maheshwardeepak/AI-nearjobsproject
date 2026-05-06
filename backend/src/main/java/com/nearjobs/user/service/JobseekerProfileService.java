package com.nearjobs.user.service;

import com.nearjobs.common.exception.BadRequestException;
import com.nearjobs.common.exception.ForbiddenException;
import com.nearjobs.common.exception.NotFoundException;
import com.nearjobs.common.geo.GeoUtils;
import com.nearjobs.user.domain.JobseekerProfile;
import com.nearjobs.user.domain.User;
import com.nearjobs.user.domain.UserRole;
import com.nearjobs.user.dto.JobseekerProfileRequest;
import com.nearjobs.user.dto.JobseekerProfileResponse;
import com.nearjobs.user.repository.JobseekerProfileRepository;
import com.nearjobs.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * CRUD for the calling user's jobseeker profile. The profile shell is created
 * automatically by {@code AuthService} on registration; this service handles
 * subsequent reads and the single PUT used to populate / replace the data.
 */
@Service
public class JobseekerProfileService {

    private static final int MAX_SKILLS    = 30;
    private static final int MAX_LANGUAGES = 10;

    private final JobseekerProfileRepository profiles;
    private final UserRepository users;

    public JobseekerProfileService(final JobseekerProfileRepository profiles, final UserRepository users) {
        this.profiles = profiles;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public JobseekerProfileResponse me(final UUID userId) {
        final JobseekerProfile p = profiles.findByUserId(userId)
                .orElseThrow(() -> new NotFoundException("Jobseeker profile not found"));
        ensureAccessibleByOwner(p, userId);
        return JobseekerProfileResponse.from(p);
    }

    @Transactional
    public JobseekerProfileResponse upsert(final UUID userId, final JobseekerProfileRequest req) {
        final User user = users.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found"));
        if (user.getRole() != UserRole.JOBSEEKER) {
            throw new ForbiddenException("Only jobseekers may edit a jobseeker profile");
        }
        validate(req);

        final JobseekerProfile p = profiles.findByUserId(userId)
                .orElseGet(() -> {
                    final JobseekerProfile fresh = new JobseekerProfile();
                    fresh.setUser(user);
                    return fresh;
                });

        if (req.headline() != null)            p.setHeadline(trimToNull(req.headline()));
        if (req.bio() != null)                 p.setBio(trimToNull(req.bio()));
        if (req.skills() != null)              p.setSkills(normaliseTokens(req.skills(), MAX_SKILLS));
        if (req.experienceYears() != null)     p.setExperienceYears(req.experienceYears());
        if (req.currentLocation() != null)     p.setCurrentLocation(GeoUtils.toPoint(req.currentLocation()));
        if (req.address() != null)             p.setAddress(trimToNull(req.address()));
        if (req.city() != null)                p.setCity(trimToNull(req.city()));
        if (req.state() != null)               p.setState(trimToNull(req.state()));
        if (req.country() != null)             p.setCountry(trimToNull(req.country()));
        if (req.pincode() != null)             p.setPincode(trimToNull(req.pincode()));
        if (req.preferredRadiusKm() != null)   p.setPreferredRadiusKm(req.preferredRadiusKm());
        if (req.preferredJobTypes() != null)   p.setPreferredJobTypes(normaliseTokens(req.preferredJobTypes(), 10));
        if (req.expectedSalaryMin() != null)   p.setExpectedSalaryMin(req.expectedSalaryMin());
        if (req.expectedSalaryMax() != null)   p.setExpectedSalaryMax(req.expectedSalaryMax());
        if (req.availability() != null)        p.setAvailability(req.availability());
        if (req.languages() != null)           p.setLanguages(normaliseTokens(req.languages(), MAX_LANGUAGES));

        return JobseekerProfileResponse.from(profiles.save(p));
    }

    /** Internal: used by the application service to fetch the profile of the calling jobseeker. */
    @Transactional(readOnly = true)
    public JobseekerProfile loadOwnedBy(final UUID userId) {
        return profiles.findByUserId(userId)
                .orElseThrow(() -> new NotFoundException("Jobseeker profile not found"));
    }

    @Transactional
    public void updateResumeUrl(final UUID userId, final String url) {
        final JobseekerProfile p = loadOwnedBy(userId);
        p.setResumeUrl(url);
        profiles.save(p);
    }

    // ====================================================================
    // Validation
    // ====================================================================
    private void validate(final JobseekerProfileRequest req) {
        final BigDecimal lo = req.expectedSalaryMin();
        final BigDecimal hi = req.expectedSalaryMax();
        if (lo != null && hi != null && hi.compareTo(lo) < 0) {
            throw new BadRequestException("expectedSalaryMax must be >= expectedSalaryMin");
        }
        if (req.skills() != null && req.skills().size() > MAX_SKILLS) {
            throw new BadRequestException("Cannot supply more than " + MAX_SKILLS + " skills");
        }
        if (req.languages() != null && req.languages().size() > MAX_LANGUAGES) {
            throw new BadRequestException("Cannot supply more than " + MAX_LANGUAGES + " languages");
        }
        if (req.preferredRadiusKm() != null
                && (req.preferredRadiusKm() < 1 || req.preferredRadiusKm() > 200)) {
            throw new BadRequestException("preferredRadiusKm must be between 1 and 200");
        }
    }

    private static void ensureAccessibleByOwner(final JobseekerProfile p, final UUID userId) {
        if (p.getUser() == null || !p.getUser().getId().equals(userId)) {
            throw new ForbiddenException("Profile does not belong to the caller");
        }
    }

    /**
     * Normalise a list of free-form tokens (skills, languages, job-types):
     * trim whitespace, lower-case, drop blanks, dedupe while preserving
     * insertion order, cap at {@code max}.
     */
    static List<String> normaliseTokens(final List<String> in, final int max) {
        if (in == null || in.isEmpty()) return new ArrayList<>();
        final List<String> out = in.stream()
                .filter(s -> s != null && !s.isBlank())
                .map(s -> s.trim().toLowerCase(Locale.ROOT))
                .distinct()
                .limit(max)
                .collect(Collectors.toCollection(ArrayList::new));
        return out;
    }

    private static String trimToNull(final String s) {
        if (s == null) return null;
        final String t = s.trim();
        return t.isEmpty() ? null : t;
    }
}
