package com.olusegunlight.reconciliation.archive.repository;

import com.olusegunlight.reconciliation.archive.document.RawStatement;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface RawStatementRepository extends MongoRepository<RawStatement, String> {
}
