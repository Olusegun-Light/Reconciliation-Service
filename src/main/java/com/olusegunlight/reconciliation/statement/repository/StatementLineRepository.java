package com.olusegunlight.reconciliation.statement.repository;

import com.olusegunlight.reconciliation.statement.entity.StatementLineEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface StatementLineRepository extends JpaRepository<StatementLineEntity, UUID> {

    List<StatementLineEntity> findByStatementIdOrderByLineNumber(UUID statementId);

    long countByStatementId(UUID statementId);
}
