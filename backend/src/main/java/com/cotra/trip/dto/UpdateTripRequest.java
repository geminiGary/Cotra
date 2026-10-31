package com.cotra.trip.dto;

import java.time.LocalDateTime;

public class UpdateTripRequest {
    private String title;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String description;

    public String getTitle() {
        return this.title;
    }

    public LocalDateTime getStartTime() {
        return this.startTime;
    }

    public LocalDateTime getEndTime() {
        return this.endTime;
    }

    public String getDescription() {
        return this.description;
    }
}
