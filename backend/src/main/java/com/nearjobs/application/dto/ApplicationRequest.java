package com.nearjobs.application.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ApplicationRequest(
        @Size(max = 5000)  String coverLetter,
        @Size(max = 500)   String resumeUrl,
        @DecimalMin("0")   BigDecimal expectedSalary
) {}
