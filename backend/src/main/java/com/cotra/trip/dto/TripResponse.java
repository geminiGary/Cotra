package com.cotra.trip.dto;

import java.time.LocalDateTime;

import com.cotra.trip.Trip;

public record TripResponse(
        long tripId,
        long creatorId,
        String title,
        LocalDateTime startTime,
        LocalDateTime endTime,
        String description,
        LocalDateTime createdAt) {

    public static TripResponse from(Trip trip) {
        return new TripResponse(
                trip.getTripId(),
                trip.getCreatorId(),
                trip.getTitle(),
                trip.getStartTime(),
                trip.getEndTime(),
                trip.getDescription(),
                trip.getCreatedAt()
        );
    }
}