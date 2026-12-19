package com.cotra.trip.dto;

import java.time.LocalDateTime;

// 整趟旅行的图文只有旅行编号和标题，未关联的到访及地区字段保留为 null。
public record MediaVisitResponse(
        long tripId,
        String tripTitle,
        Integer visitId,
        Integer locationId,
        String locationName,
        LocalDateTime visitedAt,
        Integer regionId,
        String regionName,
        Integer parentRegionId,
        String parentRegionName) {
}
