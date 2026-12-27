package com.olusegunlight.reconciliation.ledger.dto;

import com.olusegunlight.reconciliation.domain.Flow;
import com.olusegunlight.reconciliation.ledger.entity.LedgerLineEntity;

import java.time.LocalDate;

public record LedgerLineResponse(String entryId, LocalDate postedOn, long amountMinor, String currency, Flow flow,
                                 String reference) {

    public static LedgerLineResponse from(LedgerLineEntity line) {
        return new LedgerLineResponse(line.getEntryId(), line.getPostedOn(), line.getAmountMinor(),
                line.getCurrency(), line.getFlow(), line.getReference());
    }
}
