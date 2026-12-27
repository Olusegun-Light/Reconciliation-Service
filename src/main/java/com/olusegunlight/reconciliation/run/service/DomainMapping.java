package com.olusegunlight.reconciliation.run.service;

import com.olusegunlight.reconciliation.domain.LedgerLine;
import com.olusegunlight.reconciliation.domain.Money;
import com.olusegunlight.reconciliation.domain.StatementLine;
import com.olusegunlight.reconciliation.ledger.entity.LedgerLineEntity;
import com.olusegunlight.reconciliation.statement.entity.StatementLineEntity;

final class DomainMapping {

    static final String NO_REFERENCE_PREFIX = "ledger:";

    private DomainMapping() {
    }

    static StatementLine toDomain(StatementLineEntity line) {
        return new StatementLine(line.getBankLineId(), line.getValueDate(),
                new Money(line.getAmountMinor(), line.getCurrency()), line.getFlow(), line.getReference(),
                line.getNarration());
    }

    static LedgerLine toDomain(LedgerLineEntity line) {
        String reference = line.getReference() == null ? NO_REFERENCE_PREFIX + line.getEntryId() : line.getReference();
        return new LedgerLine(line.getEntryId(), line.getPostedOn(),
                new Money(line.getAmountMinor(), line.getCurrency()), line.getFlow(), reference);
    }
}
