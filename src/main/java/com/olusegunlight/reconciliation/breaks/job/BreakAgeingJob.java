package com.olusegunlight.reconciliation.breaks.job;

import com.olusegunlight.reconciliation.breaks.service.BreakReportService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnBooleanProperty("recon.breaks.ageing-job-enabled")
public class BreakAgeingJob {

    private final BreakReportService reports;

    public BreakAgeingJob(BreakReportService reports) {
        this.reports = reports;
    }

    @Scheduled(cron = "${recon.breaks.ageing-cron}", zone = "${recon.breaks.zone}")
    public void flagAgedBreaks() {
        reports.flagAgedBreaks();
    }
}
