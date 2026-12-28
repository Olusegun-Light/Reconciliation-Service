package com.olusegunlight.reconciliation.breaks.service;

import com.olusegunlight.reconciliation.breaks.config.BreakProperties;
import com.olusegunlight.reconciliation.breaks.dto.BreakReportRow;
import com.olusegunlight.reconciliation.run.entity.Break;
import com.olusegunlight.reconciliation.run.entity.BreakStatus;
import com.olusegunlight.reconciliation.run.repository.BreakRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Service
public class BreakReportService {

    private static final Logger log = LoggerFactory.getLogger(BreakReportService.class);

    private static final List<BreakStatus> UNRESOLVED = List.of(BreakStatus.OPEN, BreakStatus.INVESTIGATING);

    private final BreakRepository breaks;
    private final BreakProperties properties;
    private final Clock clock;

    public BreakReportService(BreakRepository breaks, BreakProperties properties, Clock clock) {
        this.breaks = breaks;
        this.properties = properties;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<BreakReportRow> unresolved() {
        Instant now = Instant.now(clock);
        return breaks.findByStatusInOrderByOpenedAtAsc(UNRESOLVED).stream()
                .map(found -> toRow(found, now))
                .toList();
    }

    @Transactional
    public List<Break> flagAgedBreaks() {
        Instant now = Instant.now(clock);
        List<Break> aged = breaks.findByStatusInOrderByOpenedAtAsc(UNRESOLVED).stream()
                .filter(found -> found.getAgedAlertedAt() == null)
                .filter(found -> daysOpen(found, now) > properties.agedAfterDays())
                .toList();
        for (Break found : aged) {
            found.markAgedAlerted(now);
            log.warn("Break {} ({}) has been open for {} days, assigned to {}", found.getId(), found.getKind(),
                    daysOpen(found, now), found.getAssignedTo() == null ? "nobody" : found.getAssignedTo());
        }
        return aged;
    }

    @Transactional(readOnly = true)
    public Map<AgeBucket, Long> summary() {
        Map<AgeBucket, Long> counts = new EnumMap<>(AgeBucket.class);
        for (AgeBucket bucket : AgeBucket.values()) {
            counts.put(bucket, 0L);
        }
        unresolved().forEach(row -> counts.merge(row.ageBucket(), 1L, Long::sum));
        return counts;
    }

    private BreakReportRow toRow(Break found, Instant now) {
        long days = daysOpen(found, now);
        return new BreakReportRow(found.getId(), found.getRunId(), found.getKind(), found.getStatus(),
                found.getAssignedTo(), found.getOpenedAt().atZone(properties.zone()).toLocalDate(), days,
                AgeBucket.of(days, properties.agedAfterDays()), found.getAmountDifferenceMinor(),
                found.getLedgerEntryId());
    }

    private long daysOpen(Break found, Instant now) {
        return BreakAgeing.daysOpen(found.getOpenedAt(), now, properties.zone());
    }
}
