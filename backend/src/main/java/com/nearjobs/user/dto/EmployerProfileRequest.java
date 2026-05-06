package com.nearjobs.user.dto;

import com.nearjobs.common.geo.GeoPoint;
import com.nearjobs.user.domain.CompanySize;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EmployerProfileRequest(
        @NotBlank @Size(max = 200)  String companyName,
        @Size(max = 500)            String companyLogoUrl,
        CompanySize                 companySize,
        @Size(max = 120)            String industry,
        @Size(max = 255)            String website,
        @Size(max = 5000)           String description,
        @Size(max = 20)             String gstNumber,
        @Valid                      GeoPoint primaryLocation,
        @Size(max = 500)            String address,
        @Size(max = 120)            String city,
        @Size(max = 120)            String state,
        @Size(max = 120)            String country,
        @Size(max = 20)             String pincode
) {}
