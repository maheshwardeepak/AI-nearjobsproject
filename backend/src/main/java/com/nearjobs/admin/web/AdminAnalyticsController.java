package com.nearjobs.admin.web;

import com.nearjobs.admin.dto.AnalyticsSnapshot;
import com.nearjobs.admin.service.AdminAnalyticsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("${nearjobs.api.base-path}/admin/analytics")
@Tag(name = "Admin · analytics", description = "Operational dashboard counts.")
@SecurityRequirement(name = "bearerAuth")
@PreAuthorize("hasRole('ADMIN')")
public class AdminAnalyticsController {

    private final AdminAnalyticsService analytics;

    public AdminAnalyticsController(final AdminAnalyticsService analytics) { this.analytics = analytics; }

    @GetMapping
    @Operation(summary = "Counts by status/role across the platform plus key totals.")
    public AnalyticsSnapshot snapshot() {
        return analytics.snapshot();
    }
}
