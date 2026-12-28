package com.olusegunlight.reconciliation.run.repository;

import com.olusegunlight.reconciliation.run.entity.Break;
import com.olusegunlight.reconciliation.run.entity.BreakKind;
import com.olusegunlight.reconciliation.run.entity.BreakStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface BreakRepository extends JpaRepository<Break, UUID> {

    List<Break> findByRunIdOrderByKindAscOpenedAtAsc(UUID runId);

    List<Break> findByRunIdAndKindOrderByOpenedAtAsc(UUID runId, BreakKind kind);

    List<Break> findByStatusOrderByOpenedAtAsc(BreakStatus status);

    List<Break> findByStatusAndAssignedToOrderByOpenedAtAsc(BreakStatus status, String assignedTo);

    List<Break> findByStatusInOrderByOpenedAtAsc(List<BreakStatus> statuses);
}
