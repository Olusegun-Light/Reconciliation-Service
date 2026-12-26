package com.olusegunlight.reconciliation.statement.repository;

import com.olusegunlight.reconciliation.TestcontainersConfiguration;
import com.olusegunlight.reconciliation.statement.entity.Statement;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
class StatementRepositoryTest {

    private static final String HASH = "a".repeat(64);

    @Autowired
    StatementRepository statements;

    @Test
    void theDatabaseRefusesASecondRowWithTheSameHash() {
        statements.saveAndFlush(new Statement("one.csv", HASH, 10, Instant.now()));

        assertThatThrownBy(() -> statements.saveAndFlush(new Statement("two.csv", HASH, 10, Instant.now())))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
