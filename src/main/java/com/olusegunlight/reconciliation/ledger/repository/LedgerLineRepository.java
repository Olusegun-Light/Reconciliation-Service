package com.olusegunlight.reconciliation.ledger.repository;

import com.olusegunlight.reconciliation.ledger.entity.LedgerLineEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LedgerLineRepository extends JpaRepository<LedgerLineEntity, UUID> {

    boolean existsByEntryId(String entryId);

    Optional<LedgerLineEntity> findByEntryId(String entryId);

    List<LedgerLineEntity> findByPostedOnBetweenOrderByPostedOnAscEntryIdAsc(LocalDate from, LocalDate to);

    List<LedgerLineEntity> findByClaimedByRunIdIsNullAndPostedOnBetween(LocalDate from, LocalDate to);

    long countByClaimedByRunIdIsNull();
}
