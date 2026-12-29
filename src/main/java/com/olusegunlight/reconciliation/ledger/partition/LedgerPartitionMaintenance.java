package com.olusegunlight.reconciliation.ledger.partition;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

    public List<LedgerPartition> partitions() {
        return jdbc.sql("""
                        SELECT child.relname AS name,
                               pg_get_expr(child.relpartbound, child.oid) AS bounds,
                               COALESCE(stats.n_live_tup, 0) AS approximate_rows
                        FROM pg_inherits
                        JOIN pg_class parent ON parent.oid = pg_inherits.inhparent
                        JOIN pg_class child ON child.oid = pg_inherits.inhrelid
                        LEFT JOIN pg_stat_user_tables stats ON stats.relid = child.oid
                        WHERE parent.relname = 'ledger_lines'
                        ORDER BY child.relname
                        """)
                .query(LedgerPartition.class)
                .list();
    }

    public String ensurePartition(YearMonth month) {
        return jdbc.sql("SELECT create_ledger_lines_partition(:firstDay)")
                .param("firstDay", month.atDay(1))
                .query(String.class)
                .single();
    }

    @Transactional
    public LedgerPartition detach(YearMonth month) {
        YearMonth current = YearMonth.from(Instant.now(clock).atZone(properties.zone()));
        if (!month.isBefore(current)) {
            throw new PartitionNotDetachableException("Only past months can be detached; " + month + " is not past");
        }
        String name = "ledger_lines_" + month.toString().replace('-', '_');
        LedgerPartition partition = partitions().stream()
                .filter(candidate -> candidate.name().equals(name))
                .findFirst()
                .orElseThrow(() -> new PartitionNotDetachableException("There is no partition " + name));
        jdbc.sql("ALTER TABLE ledger_lines DETACH PARTITION " + name).update();
        return partition;
    }
}
