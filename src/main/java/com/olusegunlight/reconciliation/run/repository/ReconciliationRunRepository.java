package com.olusegunlight.reconciliation.run.repository;

import com.olusegunlight.reconciliation.run.entity.ReconciliationRun;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ReconciliationRunRepository extends JpaRepository<ReconciliationRun, UUID> {

    boolean existsByStatementId(UUID statementId);
}
