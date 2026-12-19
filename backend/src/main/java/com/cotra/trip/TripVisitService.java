package com.cotra.trip;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;

import com.cotra.common.ApiException;
import com.cotra.common.ErrorCode;
import com.cotra.common.TransactionRunner;
import com.cotra.location.LocationDao;
import com.cotra.trip.dto.TripVisitRequest;
import com.cotra.trip.dto.TripVisitResponse;

@Service
public class TripVisitService {
    private final TripService tripService;
    private final LocationDao locationDao;
    private final TripVisitDao tripVisitDao;
    private final TransactionRunner transactionRunner;

    public TripVisitService(TripService tripService, LocationDao locationDao,
            TripVisitDao tripVisitDao, TransactionRunner transactionRunner) {
        this.tripService = tripService;
        this.locationDao = locationDao;
        this.tripVisitDao = tripVisitDao;
        this.transactionRunner = transactionRunner;
    }

    public List<TripVisitResponse> listVisits(long tripId, long currentUserId) throws SQLException {
        tripService.requireMember(tripId, currentUserId);
        return tripVisitDao.listByTripId(tripId, currentUserId);
    }

    public TripVisitResponse create(long tripId, long currentUserId, TripVisitRequest body) throws SQLException {
        tripService.requireMember(tripId, currentUserId);
        if (body.regionId() == null || body.regionId() <= 0) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "地区编号必须为正数");
        }
        int regionId = body.regionId();
        String name = body.locationName() == null ? "" : body.locationName().strip();
        if (name.isEmpty() || name.codePointCount(0, name.length()) > 100) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "地点名称需为 1-100 个字符");
        }
        if (body.visitedAt() == null) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "到访时间不能为空");
        }
        LocalDateTime visitedAt = body.visitedAt().withNano(0);
        if (visitedAt.getYear() < 1000 || visitedAt.getYear() > 9999) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "到访年份须在 1000 至 9999 之间");
        }

        return transactionRunner.execute(conn -> {
            if (!tripVisitDao.includesDate(conn, tripId, visitedAt.toLocalDate())) {
                throw new ApiException(ErrorCode.INVALID_INPUT, "到访日期必须在旅行期间内");
            }
            if (!locationDao.existsRegion(conn, regionId)) {
                throw new ApiException(ErrorCode.INVALID_INPUT, "地区不存在");
            }
            LocationDao.Location location = locationDao.findOrCreate(conn, regionId, name);
            int visitId;
            try {
                visitId = tripVisitDao.insert(conn, tripId, location.locationId(), visitedAt, currentUserId);
            } catch (SQLException ex) {
                if (ex.getErrorCode() == 1062) {
                    throw new ApiException(ErrorCode.CONFLICT, "该时间已记录过此地点");
                }
                throw ex;
            }
            if (visitId == 0) {
                throw new ApiException(ErrorCode.FORBIDDEN, "仅旅行成员可以添加到访记录");
            }
            return tripVisitDao.findById(conn, tripId, visitId);
        });
    }
}
