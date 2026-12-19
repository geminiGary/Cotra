package com.cotra.trip.dto;

import java.time.LocalDateTime;

public record VisitTimelineResponse(
        int visitId,
        long tripId,
        String tripTitle,
        int locationId,
        String locationName,
        int regionId,
        String regionName,
        Integer parentRegionId,
        String parentRegionName,
        LocalDateTime visitedAt) {
}
