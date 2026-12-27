package com.olusegunlight.reconciliation.ledger.service;

import com.olusegunlight.reconciliation.ledger.entity.LedgerLineEntity;
import com.olusegunlight.reconciliation.ledger.event.SettlementMovement;
import com.olusegunlight.reconciliation.ledger.repository.LedgerLineRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class LedgerLineRecorder {

    private final LedgerLineRepository lines;

    public LedgerLineRecorder(LedgerLineRepository lines) {
        this.lines = lines;
    }

    @Transactional
    public boolean record(SettlementMovement movement) {
        if (lines.existsByEntryId(movement.entryId())) {
            return false;
        }
        lines.save(new LedgerLineEntity(movement, Instant.now()));
        return true;
    }
}
