package com.cotra.trip.dto;

import java.util.List;

public record ProvinceFootprintResponse(
        int regionId,
        String regionName,
        long tripCount,
        long visitCount,
        long locationCount,
        long photoCount,
        List<City> cities) {

    public record City(
            int regionId,
            String regionName,
            long tripCount,
            long visitCount,
            long locationCount,
            long photoCount) {
    }
}
