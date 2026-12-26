package com.olusegunlight.reconciliation.statement.repository;

import com.olusegunlight.reconciliation.statement.entity.Statement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StatementRepository extends JpaRepository<Statement, UUID> {

    Optional<Statement> findByFileHash(String fileHash);

    List<Statement> findAllByOrderByUploadedAtDesc();
}
