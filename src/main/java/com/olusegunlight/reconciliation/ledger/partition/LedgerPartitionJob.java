package com.olusegunlight.reconciliation.ledger.partition;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnBooleanProperty("recon.partitions.job-enabled")
public class LedgerPartitionJob {

    private static final Logger log = LoggerFactory.getLogger(LedgerPartitionJob.class);

    private final LedgerPartitionMaintenance maintenance;

    public LedgerPartitionJob(LedgerPartitionMaintenance maintenance) {
        this.maintenance = maintenance;
    }

    @Scheduled(cron = "${recon.partitions.cron}", zone = "${recon.partitions.zone}")
    public void createUpcomingPartitions() {
        log.info("Ledger line partitions ready: {}", maintenance.ensureUpcomingPartitions());
    }
}
