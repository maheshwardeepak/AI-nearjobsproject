package com.nearjobs.user.dto;

import com.nearjobs.common.geo.GeoPoint;
import com.nearjobs.common.geo.GeoUtils;
import com.nearjobs.user.domain.CompanySize;
import com.nearjobs.user.domain.EmployerProfile;

import java.util.UUID;

public record EmployerProfileResponse(
        UUID         id,
        UUID         userId,
        String       companyName,
        String       companyLogoUrl,
        CompanySize  companySize,
        String       industry,
        String       website,
        String       description,
        String       gstNumber,
        boolean      verified,
        GeoPoint     primaryLocation,
        String       address,
        String       city,
        String       state,
        String       country,
        String       pincode
) {
    public static EmployerProfileResponse from(final EmployerProfile e) {
        return new EmployerProfileResponse(
                e.getId(),
                e.getUser() == null ? null : e.getUser().getId(),
                e.getCompanyName(),
                e.getCompanyLogoUrl(),
                e.getCompanySize(),
                e.getIndustry(),
                e.getWebsite(),
                e.getDescription(),
                e.getGstNumber(),
                e.isVerified(),
                GeoUtils.fromPoint(e.getPrimaryLocation()),
                e.getAddress(),
                e.getCity(),
                e.getState(),
                e.getCountry(),
                e.getPincode()
        );
    }
}
