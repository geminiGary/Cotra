package com.cotra.trip.dto;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

public record TripVisitRequest(
        Integer regionId,
        String locationName,
        LocalDateTime visitedAt) {

    // 按原始 JSON 类型读取，避免小数地区编号被截断、数字被转成地点名称。
    @JsonCreator
    public static TripVisitRequest fromJson(
            @JsonProperty("regionId") Object regionId,
            @JsonProperty("locationName") Object locationName,
            @JsonProperty("visitedAt") Object visitedAt) {
        return new TripVisitRequest(
                regionId instanceof Integer id ? id : null,
                locationName instanceof String name ? name : null,
                visitedAt instanceof String time ? LocalDateTime.parse(time) : null);
    }
}
