package com.cotra.photo.dto;

import java.time.LocalDateTime;

/*返回给前端的照片信息。filePath 只给后端读文件用，不直接暴露存储路径*/
public class PhotoResponse {

    private final int photoId;
    private final int tripId;
    private final Integer visitId;
    private final Integer locationId;
    private final LocalDateTime uploadedAt;
    private final String url;

    public PhotoResponse(int photoId, int tripId, Integer visitId, Integer locationId,
                         LocalDateTime uploadedAt, String url) {
        this.photoId = photoId;
        this.tripId = tripId;
        this.visitId = visitId;
        this.locationId = locationId;
        this.uploadedAt = uploadedAt;
        this.url = url;
    }

    public int getPhotoId() { return photoId; }

    public int getTripId() { return tripId; }

    public Integer getVisitId() { return visitId; }

    public Integer getLocationId() { return locationId; }

    public LocalDateTime getUploadedAt() { return uploadedAt; }

    public String getUrl() { return url; }
}
