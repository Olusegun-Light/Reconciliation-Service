package com.olusegunlight.reconciliation.ledger.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.ZoneId;

@ConfigurationProperties(prefix = "recon.ledger")
public record LedgerFeedProperties(String topic, String settlementAccount, ZoneId zone) {
}
