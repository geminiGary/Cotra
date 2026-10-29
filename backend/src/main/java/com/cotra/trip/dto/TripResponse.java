package com.cotra.trip.dto;

import java.time.LocalDateTime;
import com.cotra.trip.Trip;

public class TripResponse {
    private long tripId;
    private long creatorId;
    private String title;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String description;
    private LocalDateTime createdAt;

    public TripResponse(Trip trip) {
        this.tripId = trip.getTripId();
        this.creatorId = trip.getCreatorId();
        this.title = trip.getTitle();
        this.startTime = trip.getStartTime();
        this.endTime = trip.getEndTime();
        this.description = trip.getDescription();
        this.createdAt = trip.getCreatedAt();
    }

    public long getTripId() { return tripId; }
    public long getCreatorId() { return creatorId; }
    public String getTitle() { return title; }
    public LocalDateTime getStartTime() { return startTime; }
    public LocalDateTime getEndTime() { return endTime; }
    public String getDescription() { return description; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}