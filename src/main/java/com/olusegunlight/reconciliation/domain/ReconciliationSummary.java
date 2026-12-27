package com.olusegunlight.reconciliation.domain;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public record ReconciliationSummary(long matched, long breaks) {

    public static ReconciliationSummary of(List<MatchResult> results) {
        Map<Boolean, Long> byBreak = results.stream()
                .collect(Collectors.partitioningBy(MatchResult::isBreak, Collectors.counting()));
        return new ReconciliationSummary(byBreak.get(false), byBreak.get(true));
    }
}
