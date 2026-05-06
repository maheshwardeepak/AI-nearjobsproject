package com.nearjobs.user.service;

import com.nearjobs.common.exception.ForbiddenException;
import com.nearjobs.common.exception.NotFoundException;
import com.nearjobs.common.geo.GeoUtils;
import com.nearjobs.user.domain.EmployerProfile;
import com.nearjobs.user.domain.User;
import com.nearjobs.user.domain.UserRole;
import com.nearjobs.user.dto.EmployerProfileRequest;
import com.nearjobs.user.dto.EmployerProfileResponse;
import com.nearjobs.user.repository.EmployerProfileRepository;
import com.nearjobs.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class EmployerProfileService {

    private final EmployerProfileRepository profiles;
    private final UserRepository users;

    public EmployerProfileService(final EmployerProfileRepository profiles, final UserRepository users) {
        this.profiles = profiles;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public EmployerProfileResponse me(final UUID userId) {
        return EmployerProfileResponse.from(loadOwnedBy(userId));
    }

    @Transactional(readOnly = true)
    public EmployerProfileResponse byId(final UUID profileId) {
        return profiles.findById(profileId)
                .map(EmployerProfileResponse::from)
                .orElseThrow(() -> new NotFoundException("Employer profile not found"));
    }

    @Transactional(readOnly = true)
    public EmployerProfile loadOwnedBy(final UUID userId) {
        final User user = users.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found"));
        if (user.getRole() != UserRole.EMPLOYER) {
            throw new ForbiddenException("Only employers may access an employer profile");
        }
        return profiles.findByUserId(userId)
                .orElseThrow(() -> new NotFoundException("Employer profile not found"));
    }

    @Transactional
    public EmployerProfileResponse upsert(final UUID userId, final EmployerProfileRequest req) {
        final User user = users.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found"));
        if (user.getRole() != UserRole.EMPLOYER) {
            throw new ForbiddenException("Only employers may edit an employer profile");
        }

        final EmployerProfile p = profiles.findByUserId(userId).orElseGet(() -> {
            final EmployerProfile fresh = new EmployerProfile();
            fresh.setUser(user);
            return fresh;
        });

        // companyName is required by the entity; only overwrite if a non-blank value was supplied.
        if (req.companyName() != null && !req.companyName().isBlank()) {
            p.setCompanyName(req.companyName().trim());
        }
        if (req.companyLogoUrl() != null) p.setCompanyLogoUrl(trimToNull(req.companyLogoUrl()));
        if (req.companySize() != null)    p.setCompanySize(req.companySize());
        if (req.industry() != null)       p.setIndustry(trimToNull(req.industry()));
        if (req.website() != null)        p.setWebsite(trimToNull(req.website()));
        if (req.description() != null)    p.setDescription(trimToNull(req.description()));
        if (req.gstNumber() != null)      p.setGstNumber(trimToNull(req.gstNumber()));
        if (req.primaryLocation() != null) p.setPrimaryLocation(GeoUtils.toPoint(req.primaryLocation()));
        if (req.address() != null)        p.setAddress(trimToNull(req.address()));
        if (req.city() != null)           p.setCity(trimToNull(req.city()));
        if (req.state() != null)          p.setState(trimToNull(req.state()));
        if (req.country() != null)        p.setCountry(trimToNull(req.country()));
        if (req.pincode() != null)        p.setPincode(trimToNull(req.pincode()));

        return EmployerProfileResponse.from(profiles.save(p));
    }

    @Transactional
    public void updateLogoUrl(final UUID userId, final String url) {
        final EmployerProfile p = loadOwnedBy(userId);
        p.setCompanyLogoUrl(url);
        profiles.save(p);
    }

    private static String trimToNull(final String s) {
        if (s == null) return null;
        final String t = s.trim();
        return t.isEmpty() ? null : t;
    }
}
