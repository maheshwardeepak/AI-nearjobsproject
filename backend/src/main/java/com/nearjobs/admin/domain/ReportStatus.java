package com.nearjobs.admin.domain;

/** Moderation lifecycle for a report. Mirrors {@code report_status}. */
public enum ReportStatus {
    OPEN,
    REVIEWING,
    RESOLVED,
    DISMISSED;

    public boolean isTerminal() { return this == RESOLVED || this == DISMISSED; }
}
