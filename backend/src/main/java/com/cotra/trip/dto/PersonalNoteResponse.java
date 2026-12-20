package com.cotra.trip.dto;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonUnwrapped;

public record PersonalNoteResponse(
        int noteId,
        @JsonUnwrapped MediaVisitResponse visit,
        long authorId,
        String authorNickname,
        String title,
        @JsonInclude(JsonInclude.Include.NON_NULL) String contentPreview,
        @JsonInclude(JsonInclude.Include.NON_NULL) String content,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {
}
