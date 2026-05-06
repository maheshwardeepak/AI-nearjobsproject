package com.nearjobs.user.dto;

import com.nearjobs.common.geo.GeoPoint;
import com.nearjobs.user.domain.Availability;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

public record JobseekerProfileRequest(
        @Size(max = 160)  String headline,
        @Size(max = 5000) String bio,
        List<@Size(max = 80) String> skills,
        @Min(0)           Integer experienceYears,
        @Valid            GeoPoint currentLocation,
        @Size(max = 500)  String address,
        @Size(max = 120)  String city,
        @Size(max = 120)  String state,
        @Size(max = 120)  String country,
        @Size(max = 20)   String pincode,
        @Min(1)           Integer preferredRadiusKm,
        List<@Size(max = 30) String> preferredJobTypes,
        @DecimalMin("0")  BigDecimal expectedSalaryMin,
        @DecimalMin("0")  BigDecimal expectedSalaryMax,
        Availability      availability,
        List<@Size(max = 30) String> languages
) {}
