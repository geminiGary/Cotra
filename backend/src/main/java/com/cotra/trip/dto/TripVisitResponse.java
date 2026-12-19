package com.cotra.trip.dto;

import java.time.LocalDateTime;

public record TripVisitResponse(
        int visitId,
        long tripId,
        int locationId,
        String locationName,
        int regionId,
        String regionName,
        Integer parentRegionId,
        String parentRegionName,
        LocalDateTime visitedAt) {
}
