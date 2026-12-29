package com.olusegunlight.reconciliation.ledger.partition;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
class PartitionMigrationTest {

    @Container
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18-alpine");

    @Test
    void existingLedgerLinesSurviveTheMoveIntoMonthlyPartitions() {
        DriverManagerDataSource dataSource =
                new DriverManagerDataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
        JdbcTemplate jdbc = new JdbcTemplate(dataSource);

        migrateTo(dataSource, "7");
        jdbc.update("""
                INSERT INTO ledger_lines (id, entry_id, posted_on, amount_minor, currency, flow, reference, received_at)
                VALUES (gen_random_uuid(), 'OLD-NOV', '2026-11-20', 500000, 'NGN', 'IN', 'FLW-NOV', now()),
                       (gen_random_uuid(), 'OLD-DEC', '2026-12-27', 250000, 'NGN', 'IN', NULL, now())
                """);

        migrateTo(dataSource, "8");

        assertThat(jdbc.queryForObject("SELECT count(*) FROM pg_partitioned_table "
                + "WHERE partrelid = 'ledger_lines'::regclass", Long.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM ledger_lines", Long.class)).isEqualTo(2);
        assertThat(jdbc.queryForObject("SELECT tableoid::regclass::text FROM ledger_lines WHERE entry_id = 'OLD-NOV'",
                String.class)).isEqualTo("ledger_lines_2026_11");
        assertThat(jdbc.queryForObject("SELECT tableoid::regclass::text FROM ledger_lines WHERE entry_id = 'OLD-DEC'",
                String.class)).isEqualTo("ledger_lines_2026_12");
    }

    private static void migrateTo(DriverManagerDataSource dataSource, String version) {
        Flyway.configure()
                .dataSource(dataSource)
                .locations("classpath:db/migration")
                .target(version)
                .load()
                .migrate();
    }
}
