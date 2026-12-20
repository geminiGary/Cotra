package com.cotra.photo.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

public class PhotoOrderRequest extends PhotoIdsRequest {
    private final List<Integer> originalPhotoIds;

    @JsonCreator
    public PhotoOrderRequest(@JsonProperty("originalPhotoIds") List<?> originalPhotoIds,
                             @JsonProperty("photoIds") List<?> photoIds) {
        super(photoIds);
        this.originalPhotoIds = originalPhotoIds == null ? null
                : originalPhotoIds.stream().map(PhotoIdsRequest::integerId).toList();
    }

    public List<Integer> getOriginalPhotoIds() {
        return originalPhotoIds;
    }
}
