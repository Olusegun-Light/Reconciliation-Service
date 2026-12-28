package com.olusegunlight.reconciliation.breaks.service;

import com.olusegunlight.reconciliation.breaks.entity.BreakNote;
import com.olusegunlight.reconciliation.breaks.repository.BreakNoteRepository;
import com.olusegunlight.reconciliation.run.entity.Break;
import com.olusegunlight.reconciliation.run.repository.BreakRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.olusegunlight.reconciliation.run.entity.BreakStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class BreakService {

    private final BreakRepository breaks;
    private final BreakNoteRepository notes;

    public BreakService(BreakRepository breaks, BreakNoteRepository notes) {
        this.breaks = breaks;
        this.notes = notes;
    }

    @Transactional(readOnly = true)
    public Break get(UUID id) {
        return breaks.findById(id).orElseThrow(() -> new BreakNotFoundException(id));
    }

    @Transactional(readOnly = true)
    public List<BreakNote> notesOf(UUID id) {
        return notes.findByBreakIdOrderByCreatedAtAsc(id);
    }

    @Transactional
    public Break startInvestigating(UUID id, long expectedVersion, String operator) {
        Break found = loadAt(id, expectedVersion);
        found.startInvestigating(operator);
        return breaks.saveAndFlush(found);
    }

    @Transactional
    public Break resolve(UUID id, long expectedVersion, String operator, String resolution) {
        Break found = loadAt(id, expectedVersion);
        found.resolve(operator, resolution, Instant.now());
        return breaks.saveAndFlush(found);
    }

    @Transactional
    public BreakNote addNote(UUID id, String author, String body) {
        get(id);
        return notes.save(new BreakNote(id, author, body, Instant.now()));
    }

    @Transactional
    public Break release(UUID id, long expectedVersion, String operator) {
        Break found = loadAt(id, expectedVersion);
        if (!operator.equals(found.getAssignedTo())) {
            throw new NotAssigneeException(operator, found.getAssignedTo());
        }
        found.release();
        return breaks.saveAndFlush(found);
    }

    @Transactional(readOnly = true)
    public List<Break> search(BreakStatus status, String assignedTo) {
        return assignedTo == null
                ? breaks.findByStatusOrderByOpenedAtAsc(status)
                : breaks.findByStatusAndAssignedToOrderByOpenedAtAsc(status, assignedTo);
    }

    private Break loadAt(UUID id, long expectedVersion) {
        Break found = get(id);
        if (found.getVersion() != expectedVersion) {
            throw new StaleBreakException(expectedVersion, found.getVersion());
        }
        return found;
    }
}
