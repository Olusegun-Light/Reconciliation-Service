package com.olusegunlight.reconciliation.breaks.dto;

import com.olusegunlight.reconciliation.breaks.entity.BreakNote;

import java.time.Instant;

public record NoteResponse(String author, String body, Instant createdAt) {

    public static NoteResponse from(BreakNote note) {
        return new NoteResponse(note.getAuthor(), note.getBody(), note.getCreatedAt());
    }
}
