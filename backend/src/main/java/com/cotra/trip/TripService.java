package com.cotra.trip;

import java.sql.SQLException;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.cotra.common.ApiException;

@Service
public class TripService {
    private final TripDao tripDao;

    public TripService(TripDao tripDao) {
        this.tripDao = tripDao;
    }

    public Trip getById(long tripId, Long currentUserId)
            throws SQLException {
        if (currentUserId == null) {
            throw new ApiException("UNAUTHENTICATED", "请先登录");
        }
        if (tripId <= 0) {
            throw new ApiException("INVALID_INPUT", "旅行编号必须为正数");
        }
        Optional<Trip> optionalTrip = tripDao.findById(tripId);
        if (optionalTrip.isEmpty()) {
            throw new ApiException("TRIP_NOT_FOUND", "旅行不存在");
        }
        Trip trip = optionalTrip.get();
        if (trip.getCreatorId() != currentUserId) {
            throw new ApiException("FORBIDDEN", "没有权限查看这趟旅行");
        }
        return trip;
    }
}