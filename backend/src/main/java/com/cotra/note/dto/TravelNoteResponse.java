package com.cotra.note.dto;

import java.time.LocalDateTime;

public record TravelNoteResponse(
        int noteId,
        long tripId,
        Integer visitId,
        Integer locationId,
        String locationName,
        LocalDateTime visitedAt,
        long authorId,
        String authorNickname,
        String title,
        String content,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {
}
