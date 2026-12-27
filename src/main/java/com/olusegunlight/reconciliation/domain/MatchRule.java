package com.olusegunlight.reconciliation.domain;

import java.util.List;

public interface MatchRule {

    int DATE_TOLERANCE_DAYS = 2;

    List<MatchResult> match(List<StatementLine> bank, List<LedgerLine> ledger);
}
