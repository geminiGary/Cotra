package com.cotra.photo.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

/* 通过 visitId 指定到访。兼容只有一次到访的 locationId，两个编号都为空时移回旅行相册。 */
public class MovePhotosRequest extends PhotoIdsRequest {

    private final Integer visitId;
    private final Integer locationId;

    @JsonCreator
    public MovePhotosRequest(@JsonProperty("photoIds") List<?> photoIds,
                             @JsonProperty("visitId") Object visitId,
                             @JsonProperty("locationId") Object locationId) {
        super(photoIds);
        this.visitId = integerId(visitId);
        this.locationId = integerId(locationId);
    }

    public Integer getVisitId() { return visitId; }

    public Integer getLocationId() { return locationId; }
}
