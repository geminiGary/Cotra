package com.cotra.trip;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.cotra.trip.dto.ProvinceFootprintResponse;
import com.cotra.trip.dto.ProvinceFootprintResponse.City;
import com.cotra.trip.dto.TravelStatisticsResponse;

@Service
public class FootprintService {
    private final FootprintDao footprintDao;

    public FootprintService(FootprintDao footprintDao) {
        this.footprintDao = footprintDao;
    }

    public List<ProvinceFootprintResponse> listFootprints(long currentUserId) throws SQLException {
        List<ProvinceFootprintResponse> provinces = new ArrayList<>();
        Map<Integer, List<City>> citiesByProvince = new HashMap<>();
        for (FootprintDao.RegionCounts row : footprintDao.listRegionCounts(currentUserId)) {
            List<City> cities = citiesByProvince.computeIfAbsent(row.provinceId(), id -> new ArrayList<>());
            // 省级合计由 SQL 独立去重，同一趟旅行跨多个城市也只算一次。
            if (row.cityId() == null) {
                provinces.add(new ProvinceFootprintResponse(row.provinceId(), row.regionName(),
                        row.tripCount(), row.visitCount(), row.locationCount(), row.photoCount(), cities));
            } else {
                cities.add(new City(row.cityId(), row.regionName(), row.tripCount(),
                        row.visitCount(), row.locationCount(), row.photoCount()));
            }
        }
        return provinces;
    }

    public TravelStatisticsResponse getStatistics(long currentUserId) throws SQLException {
        return footprintDao.getStatistics(currentUserId);
    }
}
