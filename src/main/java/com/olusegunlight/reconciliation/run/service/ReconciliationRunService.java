package com.olusegunlight.reconciliation.run.service;

import com.olusegunlight.reconciliation.domain.LedgerLine;
import com.olusegunlight.reconciliation.domain.MatchResult;
import com.olusegunlight.reconciliation.domain.MatchResult.AmountMismatch;
import com.olusegunlight.reconciliation.domain.MatchResult.DateMismatch;
import com.olusegunlight.reconciliation.domain.MatchResult.Matched;
import com.olusegunlight.reconciliation.domain.MatchResult.MatchedGroup;
import com.olusegunlight.reconciliation.domain.MatchResult.OnlyInBank;
import com.olusegunlight.reconciliation.domain.MatchResult.OnlyInLedger;
import com.olusegunlight.reconciliation.domain.MatchRule;
import com.olusegunlight.reconciliation.domain.Reconciler;
import com.olusegunlight.reconciliation.domain.StatementLine;
import com.olusegunlight.reconciliation.ledger.entity.LedgerLineEntity;
import com.olusegunlight.reconciliation.ledger.repository.LedgerLineRepository;
import com.olusegunlight.reconciliation.run.entity.Break;
import com.olusegunlight.reconciliation.run.entity.BreakKind;
import com.olusegunlight.reconciliation.run.entity.ReconciliationRun;
import com.olusegunlight.reconciliation.run.repository.BreakRepository;
import com.olusegunlight.reconciliation.run.repository.ReconciliationRunRepository;
import com.olusegunlight.reconciliation.statement.entity.Statement;
import com.olusegunlight.reconciliation.statement.entity.StatementLineEntity;
import com.olusegunlight.reconciliation.statement.entity.StatementStatus;
import com.olusegunlight.reconciliation.statement.repository.StatementLineRepository;
import com.olusegunlight.reconciliation.statement.repository.StatementRepository;
import com.olusegunlight.reconciliation.statement.service.StatementNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ReconciliationRunService {

    private final StatementRepository statements;
    private final StatementLineRepository statementLines;
    private final LedgerLineRepository ledgerLines;
    private final ReconciliationRunRepository runs;
    private final BreakRepository breaks;
    private final Clock clock;
    private final Reconciler reconciler = new Reconciler();

    public ReconciliationRunService(StatementRepository statements, StatementLineRepository statementLines,
                                    LedgerLineRepository ledgerLines, ReconciliationRunRepository runs,
                                    BreakRepository breaks, Clock clock) {
        this.statements = statements;
        this.statementLines = statementLines;
        this.ledgerLines = ledgerLines;
        this.runs = runs;
        this.breaks = breaks;
        this.clock = clock;
    }

    @Transactional
    public ReconciliationRun reconcile(UUID statementId) {
        Statement statement = statements.findById(statementId)
                .orElseThrow(() -> new StatementNotFoundException(statementId));
        if (statement.getStatus() != StatementStatus.COMPLETED) {
            throw new StatementNotReadyException(statementId, statement.getStatus());
        }
        if (runs.existsByStatementId(statementId)) {
            throw new RunAlreadyExistsException(statementId);
        }

        List<StatementLineEntity> bankRows = statementLines.findByStatementIdOrderByLineNumber(statementId);
        LocalDate firstDay = bankRows.stream().map(StatementLineEntity::getValueDate)
                .min(Comparator.naturalOrder()).orElseThrow();
        LocalDate lastDay = bankRows.stream().map(StatementLineEntity::getValueDate)
                .max(Comparator.naturalOrder()).orElseThrow();
        List<LedgerLineEntity> ledgerRows = ledgerLines.findByClaimedByRunIdIsNullAndPostedOnBetween(
                firstDay.minusDays(MatchRule.DATE_TOLERANCE_DAYS), lastDay.plusDays(MatchRule.DATE_TOLERANCE_DAYS));

        Map<String, StatementLineEntity> bankById = bankRows.stream()
                .collect(Collectors.toMap(StatementLineEntity::getBankLineId, Function.identity()));
        Map<String, LedgerLineEntity> ledgerById = ledgerRows.stream()
                .collect(Collectors.toMap(LedgerLineEntity::getEntryId, Function.identity()));

        List<StatementLine> bank = bankRows.stream().map(DomainMapping::toDomain).toList();
        List<LedgerLine> ledger = ledgerRows.stream().map(DomainMapping::toDomain).toList();

        Instant now = Instant.now(clock);
        ReconciliationRun run = runs.save(new ReconciliationRun(statementId, now));
        UUID runId = run.getId();
        int matched = 0;
        List<Break> found = new ArrayList<>();

        for (MatchResult result : reconciler.reconcile(bank, ledger)) {
            switch (result) {
                case Matched _, MatchedGroup _ -> matched++;
                case AmountMismatch mismatch -> found.add(Break.amountMismatch(runId,
                        bankById.get(mismatch.bank().id()).getId(), mismatch.ledger().entryId(),
                        mismatch.difference().minor(), now));
                case DateMismatch mismatch -> found.add(Break.dateMismatch(runId,
                        bankById.get(mismatch.bank().id()).getId(), mismatch.ledger().entryId(),
                        (int) mismatch.daysApart(), now));
                case OnlyInBank(StatementLine line) -> found.add(Break.onlyInBank(runId,
                        bankById.get(line.id()).getId(), now));
                case OnlyInLedger(LedgerLine line) -> {
                    if (line.postedOn().isBefore(firstDay) || line.postedOn().isAfter(lastDay)) {
                        continue;
                    }
                    found.add(Break.onlyInLedger(runId, line.entryId(), now));
                }
            }
            result.ledgerLines().forEach(line -> ledgerById.get(line.entryId()).claimFor(runId));
        }

        breaks.saveAll(found);
        run.recordTotals(matched, found.size());
        return run;
    }

    @Transactional(readOnly = true)
    public ReconciliationRun get(UUID runId) {
        return runs.findById(runId).orElseThrow(() -> new RunNotFoundException(runId));
    }

    @Transactional(readOnly = true)
    public List<Break> breaksOf(UUID runId, BreakKind kind) {
        if (!runs.existsById(runId)) {
            throw new RunNotFoundException(runId);
        }
        return kind == null
                ? breaks.findByRunIdOrderByKindAscOpenedAtAsc(runId)
                : breaks.findByRunIdAndKindOrderByOpenedAtAsc(runId, kind);
    }

    @Transactional(readOnly = true)
    public Map<BreakKind, Long> breakdownOf(UUID runId) {
        return breaksOf(runId, null).stream()
                .collect(Collectors.groupingBy(Break::getKind, () -> new EnumMap<>(BreakKind.class),
                        Collectors.counting()));
    }
}
