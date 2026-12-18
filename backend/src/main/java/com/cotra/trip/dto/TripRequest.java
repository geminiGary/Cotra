package com.cotra.trip.dto;

import java.time.LocalDateTime;

public record TripRequest(
        String title,
        LocalDateTime startTime,
        LocalDateTime endTime,
        String description) {
}