package com.olusegunlight.reconciliation.statement.dto;

import com.olusegunlight.reconciliation.domain.Flow;
import com.olusegunlight.reconciliation.statement.entity.StatementLineEntity;

import java.time.LocalDate;

public record StatementLineResponse(int lineNumber, String bankLineId, LocalDate valueDate, long amountMinor,
                                    String currency, Flow flow, String reference, String narration) {

    public static StatementLineResponse from(StatementLineEntity line) {
        return new StatementLineResponse(line.getLineNumber(), line.getBankLineId(), line.getValueDate(),
                line.getAmountMinor(), line.getCurrency(), line.getFlow(), line.getReference(), line.getNarration());
    }
}
