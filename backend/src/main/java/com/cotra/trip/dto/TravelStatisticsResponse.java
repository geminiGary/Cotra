package com.cotra.trip.dto;

public record TravelStatisticsResponse(
        long tripCount,
        long provinceCount,
        long cityCount,
        long locationCount,
        long visitCount,
        long photoCount) {
}
