package com.olusegunlight.reconciliation.ledger.partition;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

@Service
public class LedgerPartitionMaintenance {

    private final JdbcClient jdbc;
    private final PartitionProperties properties;
    private final Clock clock;

    public LedgerPartitionMaintenance(JdbcClient jdbc, PartitionProperties properties, Clock clock) {
        this.jdbc = jdbc;
        this.properties = properties;
        this.clock = clock;
    }

    public List<String> ensureUpcomingPartitions() {
        YearMonth current = YearMonth.from(Instant.now(clock).atZone(properties.zone()));
        List<String> partitions = new ArrayList<>();
        for (int i = 0; i <= properties.monthsAhead(); i++) {
            partitions.add(ensurePartition(current.plusMonths(i)));
        }
        return partitions;
    }

    public String ensurePartition(YearMonth month) {
        return jdbc.sql("SELECT create_ledger_lines_partition(:firstDay)")
                .param("firstDay", month.atDay(1))
                .query(String.class)
                .single();
    }
}
