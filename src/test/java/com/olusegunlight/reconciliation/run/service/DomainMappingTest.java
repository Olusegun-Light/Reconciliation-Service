package com.olusegunlight.reconciliation.run.service;

import com.olusegunlight.reconciliation.domain.Flow;
import com.olusegunlight.reconciliation.ledger.entity.LedgerLineEntity;
import com.olusegunlight.reconciliation.ledger.event.SettlementMovement;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class DomainMappingTest {

    private static final LocalDate DAY = LocalDate.of(2027, 3, 10);

    @Test
    void aLedgerLineKeepsItsRealReference() {
        LedgerLineEntity line = new LedgerLineEntity(
                new SettlementMovement("E1", DAY, 100, "NGN", Flow.IN, "FLW-1"), Instant.now());

        assertThat(DomainMapping.toDomain(line).reference()).isEqualTo("FLW-1");
    }

    @Test
    void aLedgerLineWithoutAReferenceGetsAPlaceholderThatCannotMatchABankReference() {
        LedgerLineEntity line = new LedgerLineEntity(
                new SettlementMovement("E2", DAY, 100, "NGN", Flow.OUT, null), Instant.now());

        assertThat(DomainMapping.toDomain(line).reference()).isEqualTo("ledger:E2");
    }
}
