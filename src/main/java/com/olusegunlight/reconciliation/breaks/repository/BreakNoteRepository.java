package com.olusegunlight.reconciliation.breaks.repository;

import com.olusegunlight.reconciliation.breaks.entity.BreakNote;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface BreakNoteRepository extends JpaRepository<BreakNote, UUID> {

    List<BreakNote> findByBreakIdOrderByCreatedAtAsc(UUID breakId);
}
