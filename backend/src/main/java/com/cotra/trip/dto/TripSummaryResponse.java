package com.cotra.trip.dto;

import java.time.LocalDateTime;

public record TripSummaryResponse(
        long tripId,
        long creatorId,
        String creatorNickname,
        String myRole,
        String title,
        LocalDateTime startTime,
        LocalDateTime endTime,
        String description,
        LocalDateTime createdAt,
        int memberCount) {
}