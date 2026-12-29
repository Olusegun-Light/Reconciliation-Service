package com.olusegunlight.reconciliation.ledger.partition;

import com.olusegunlight.reconciliation.TestcontainersConfiguration;
import com.olusegunlight.reconciliation.domain.Flow;
import com.olusegunlight.reconciliation.ledger.event.SettlementMovement;
import com.olusegunlight.reconciliation.ledger.service.LedgerLineRecorder;
import com.olusegunlight.reconciliation.support.MutableClock;
import com.olusegunlight.reconciliation.support.TestClockConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, TestClockConfiguration.class})
class LedgerPartitioningTest {

    @Autowired
    LedgerPartitionMaintenance maintenance;

    @Autowired
    LedgerLineRecorder recorder;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    MutableClock clock;

    @Autowired
    MockMvcTester mvc;

    @AfterEach
    void cleanUp() {
        clock.reset();
        jdbc.update("DELETE FROM ledger_lines WHERE entry_id LIKE 'P-%'");
    }

    @Test
    void eachLineIsStoredInItsMonthsPartition() {
        maintenance.ensurePartition(YearMonth.of(2035, 5));

        record("P-MAY", LocalDate.of(2035, 5, 10));
        record("P-FAR", LocalDate.of(2041, 1, 1));

        assertThat(partitionOf("P-MAY")).isEqualTo("ledger_lines_2035_05");
        assertThat(partitionOf("P-FAR")).isEqualTo("ledger_lines_default");
    }

    @Test
    void upcomingPartitionsAreCreatedAheadAndAskingAgainIsHarmless() {
        clock.setTo(Instant.parse("2035-01-15T09:00:00Z"));

        List<String> first = maintenance.ensureUpcomingPartitions();
        List<String> second = maintenance.ensureUpcomingPartitions();

        assertThat(first).containsExactly("ledger_lines_2035_01", "ledger_lines_2035_02", "ledger_lines_2035_03");
        assertThat(second).isEqualTo(first);
    }

    @Test
    void aOneMonthQueryOnlyReadsThatMonthsPartition() {
        maintenance.ensurePartition(YearMonth.of(2035, 5));
        maintenance.ensurePartition(YearMonth.of(2035, 6));

        String plan = String.join("\n", jdbc.queryForList(
                "EXPLAIN SELECT * FROM ledger_lines WHERE posted_on BETWEEN '2035-05-01' AND '2035-05-31'",
                String.class));

        assertThat(plan).contains("ledger_lines_2035_05")
                .doesNotContain("ledger_lines_2035_06")
                .doesNotContain("ledger_lines_default");
    }

    @Test
    void theSameLedgerEntryIsStillRecordedOnlyOnce() {
        maintenance.ensurePartition(YearMonth.of(2035, 5));
        record("P-ONCE", LocalDate.of(2035, 5, 10));
        record("P-ONCE", LocalDate.of(2035, 5, 10));

        assertThat(jdbc.queryForObject("SELECT count(*) FROM ledger_lines WHERE entry_id = 'P-ONCE'", Long.class))
                .isEqualTo(1);
    }

    @Test
    void partitionsAreListedWithTheirDateRange() {
        maintenance.ensurePartition(YearMonth.of(2035, 5));

        assertThat(maintenance.partitions())
                .filteredOn(partition -> partition.name().equals("ledger_lines_2035_05"))
                .singleElement()
                .satisfies(partition -> assertThat(partition.bounds())
                        .isEqualTo("FOR VALUES FROM ('2035-05-01') TO ('2035-06-01')"));
    }

    @Test
    void aPastMonthCanBeDetachedButNotTheCurrentOne() {
        maintenance.ensurePartition(YearMonth.of(2035, 5));
        record("P-OLD", LocalDate.of(2035, 5, 10));
        clock.setTo(Instant.parse("2035-08-01T09:00:00Z"));

        assertThat(mvc.post().uri("/api/v1/admin/ledger-partitions/2035-08/detach").exchange())
                .hasStatus(HttpStatus.CONFLICT);
        assertThat(mvc.post().uri("/api/v1/admin/ledger-partitions/2035-05/detach").exchange())
                .hasStatusOk();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM ledger_lines WHERE entry_id = 'P-OLD'", Long.class))
                .isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM ledger_lines_2035_05", Long.class)).isEqualTo(1);
        jdbc.execute("DROP TABLE ledger_lines_2035_05");
    }

    private void record(String entryId, LocalDate postedOn) {
        recorder.record(new SettlementMovement(entryId, postedOn, 1_000, "NGN", Flow.IN, "FLW-" + entryId));
    }

    private String partitionOf(String entryId) {
        return jdbc.queryForObject("SELECT tableoid::regclass::text FROM ledger_lines WHERE entry_id = ?",
                String.class, entryId);
    }
}
