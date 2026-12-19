package com.cotra.photo;

import java.time.LocalDateTime;

public class Photo {

    private final int photoId;
    private final int tripId;
    private final Integer visitId;
    private final Integer locationId;
    private final String filePath;
    private final LocalDateTime uploadedAt;

    public Photo(int photoId, int tripId, Integer visitId, Integer locationId,
                 String filePath, LocalDateTime uploadedAt) {
        this.photoId = photoId;
        this.tripId = tripId;
        this.visitId = visitId;
        this.locationId = locationId;
        this.filePath = filePath;
        this.uploadedAt = uploadedAt;
    }

    public int getPhotoId() {
        return photoId;
    }

    public int getTripId() {
        return tripId;
    }

    public Integer getVisitId() {
        return visitId;
    }

    public Integer getLocationId() {
        return locationId;
    }

    public String getFilePath() {
        return filePath;
    }

    public LocalDateTime getUploadedAt() {
        return uploadedAt;
    }
}
