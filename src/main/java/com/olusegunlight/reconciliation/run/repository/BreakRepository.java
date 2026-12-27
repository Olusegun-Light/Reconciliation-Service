package com.olusegunlight.reconciliation.run.repository;

import com.olusegunlight.reconciliation.run.entity.Break;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface BreakRepository extends JpaRepository<Break, UUID> {

    List<Break> findByRunIdOrderByKindAscOpenedAtAsc(UUID runId);
}
