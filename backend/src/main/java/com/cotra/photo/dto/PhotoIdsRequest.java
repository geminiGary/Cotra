package com.cotra.photo.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

public class PhotoIdsRequest {

    private final List<Integer> photoIds;

    @JsonCreator
    public PhotoIdsRequest(@JsonProperty("photoIds") List<?> photoIds) {
        this.photoIds = photoIds == null ? null : photoIds.stream().map(PhotoIdsRequest::integerId).toList();
    }

    public List<Integer> getPhotoIds() { return photoIds; }

    // 读取原始 JSON 数值，避免小数被截断后误移或误删其他照片。
    protected static Integer integerId(Object value) {
        if (value == null || value instanceof Integer) {
            return (Integer) value;
        }
        throw new IllegalArgumentException("编号必须是整数");
    }
}
