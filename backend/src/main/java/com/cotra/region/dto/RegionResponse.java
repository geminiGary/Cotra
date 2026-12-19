package com.cotra.region.dto;

public record RegionResponse(
        int regionId,
        String name,
        int level,
        Integer parentId) {
}
