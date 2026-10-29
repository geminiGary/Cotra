package com.cotra.trip;

import java.time.LocalDateTime;

public class Trip {
    private long tripId;
    private long creatorId;
    private String title;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String description;
    private LocalDateTime createdAt;

    public Trip(long tripId, long creatorId, String title, LocalDateTime startTime,
                LocalDateTime endTime, String description, LocalDateTime createdAt) {
        this.tripId = tripId;
        this.creatorId = creatorId;
        this.title = title;
        this.startTime = startTime;
        this.endTime = endTime;
        this.description = description;
        this.createdAt = createdAt;
    }

    public long getTripId() {
        return tripId;
    }

    public long getCreatorId() {
        return creatorId;
    }

    public String getTitle() {
        return title;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public String getDescription() {
        return description;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
