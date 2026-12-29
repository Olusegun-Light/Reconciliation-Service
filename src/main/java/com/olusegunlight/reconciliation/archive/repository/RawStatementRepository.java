package com.olusegunlight.reconciliation.archive.repository;

import com.olusegunlight.reconciliation.archive.document.RawStatement;
import com.olusegunlight.reconciliation.archive.document.RawStatementSummary;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface RawStatementRepository extends MongoRepository<RawStatement, String> {

    List<RawStatementSummary> findByFormatOrderByArchivedAtDesc(String format);
}
