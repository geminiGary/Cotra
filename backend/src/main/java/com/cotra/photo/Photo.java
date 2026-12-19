package com.cotra.photo;

import java.time.LocalDateTime;

public class Photo {

    private final int photoId;
    private final int tripId;
    private final Integer locationId;
    private final String filePath;
    private final LocalDateTime uploadedAt;

    //查询用
    public Photo(int photoId, int tripId, Integer locationId,
                 String filePath, LocalDateTime uploadedAt) {
        this.photoId = photoId;
        this.tripId = tripId;
        this.locationId = locationId;
        this.filePath = filePath;
        this.uploadedAt = uploadedAt;
    }

    //插入用，photoId和uploadedAt由数据库生成
    public Photo(int tripId, Integer locationId, String filePath) {
        this(0, tripId, locationId, filePath, null);
    }

    public int getPhotoId() {
        return photoId;
    }

    public int getTripId() {
        return tripId;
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
