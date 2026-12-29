package com.olusegunlight.reconciliation.ledger.partition;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.ZoneId;

@ConfigurationProperties(prefix = "recon.partitions")
public record PartitionProperties(boolean jobEnabled, String cron, int monthsAhead, ZoneId zone) {

    public PartitionProperties {
        if (monthsAhead < 1) {
            throw new IllegalArgumentException("recon.partitions.months-ahead must be at least 1");
        }
    }
}
