package com.cotra.note.dto;

import java.time.LocalDateTime;

public record TravelNoteResponse(
        int noteId,
        long tripId,
        Integer visitId,
        long authorId,
        String authorNickname,
        String title,
        String content,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {
}
