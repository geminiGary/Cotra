package com.cotra.trip.dto;

import java.time.LocalDateTime;

public record TripVisitResponse(
        int visitId,
        long tripId,
        int locationId,
        int regionId,
        String locationName,
        LocalDateTime visitedAt) {
}
