package com.olusegunlight.reconciliation.breaks.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.ZoneId;

@ConfigurationProperties(prefix = "recon.breaks")
public record BreakProperties(ZoneId zone, int agedAfterDays, boolean ageingJobEnabled, String ageingCron) {

    public BreakProperties {
        if (agedAfterDays < 1) {
            throw new IllegalArgumentException("recon.breaks.aged-after-days must be at least 1");
        }
    }
}
