package com.nearjobs.user.dto;

import com.nearjobs.common.geo.GeoPoint;
import com.nearjobs.common.geo.GeoUtils;
import com.nearjobs.user.domain.Availability;
import com.nearjobs.user.domain.JobseekerProfile;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record JobseekerProfileResponse(
        UUID            id,
        UUID            userId,
        String          headline,
        String          bio,
        List<String>    skills,
        int             experienceYears,
        GeoPoint        currentLocation,
        String          address,
        String          city,
        String          state,
        String          country,
        String          pincode,
        int             preferredRadiusKm,
        List<String>    preferredJobTypes,
        BigDecimal      expectedSalaryMin,
        BigDecimal      expectedSalaryMax,
        String          resumeUrl,
        Availability    availability,
        List<String>    languages
) {
    public static JobseekerProfileResponse from(final JobseekerProfile p) {
        return new JobseekerProfileResponse(
                p.getId(),
                p.getUser() == null ? null : p.getUser().getId(),
                p.getHeadline(),
                p.getBio(),
                p.getSkills() == null ? List.of() : List.copyOf(p.getSkills()),
                p.getExperienceYears(),
                GeoUtils.fromPoint(p.getCurrentLocation()),
                p.getAddress(),
                p.getCity(),
                p.getState(),
                p.getCountry(),
                p.getPincode(),
                p.getPreferredRadiusKm(),
                p.getPreferredJobTypes() == null ? List.of() : List.copyOf(p.getPreferredJobTypes()),
                p.getExpectedSalaryMin(),
                p.getExpectedSalaryMax(),
                p.getResumeUrl(),
                p.getAvailability(),
                p.getLanguages() == null ? List.of() : List.copyOf(p.getLanguages())
        );
    }
}
