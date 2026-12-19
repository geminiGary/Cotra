package com.cotra.trip.dto;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonUnwrapped;

public record PersonalPhotoResponse(
        int photoId,
        @JsonUnwrapped MediaVisitResponse visit,
        String caption,
        LocalDateTime shotTime,
        int displayOrder,
        LocalDateTime uploadedAt,
        String url) {
}
