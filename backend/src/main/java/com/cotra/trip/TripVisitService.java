package com.cotra.trip;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;

import com.cotra.common.ApiException;
import com.cotra.common.ErrorCode;
import com.cotra.common.TransactionRunner;
import com.cotra.location.LocationDao;
import com.cotra.trip.dto.TripVisitRequest;
import com.cotra.trip.dto.TripVisitResponse;
import com.cotra.trip.dto.VisitTimelineResponse;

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

    public List<VisitTimelineResponse> listTimeline(long currentUserId, LocalDate startDate,
            LocalDate endDate, Integer regionId) throws SQLException {
        if (currentUserId <= 0) {
            throw new ApiException(ErrorCode.UNAUTHENTICATED);
        }
        validateTimelineDate(startDate);
        validateTimelineDate(endDate);
        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "查询开始日期不能晚于结束日期");
        }
        if (regionId != null && regionId <= 0) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "地区编号必须为正数");
        }
        return tripVisitDao.listTimeline(currentUserId, startDate, endDate, regionId);
    }

    public TripVisitResponse create(long tripId, long currentUserId, TripVisitRequest body) throws SQLException {
        tripService.requireMember(tripId, currentUserId);
        TripVisitRequest request = validateRequest(body);
        return transactionRunner.execute(conn -> {
            int locationId = resolveLocation(conn, tripId, request);
            int visitId;
            try {
                visitId = tripVisitDao.insert(conn, tripId, locationId, request.visitedAt(), currentUserId);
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

    public TripVisitResponse update(long tripId, int visitId, long currentUserId, TripVisitRequest body)
            throws SQLException {
        tripService.requireMember(tripId, currentUserId);
        validateVisitId(visitId);
        TripVisitRequest request = validateRequest(body);
        return transactionRunner.execute(conn -> {
            lockTripForMember(conn, tripId, currentUserId);
            if (!tripVisitDao.lockVisit(conn, tripId, visitId)) {
                throw new ApiException(ErrorCode.NOT_FOUND, "到访记录不存在");
            }
            int locationId = resolveLocation(conn, tripId, request);
            try {
                tripVisitDao.update(conn, tripId, visitId, locationId, request.visitedAt());
            } catch (SQLException ex) {
                if (ex.getErrorCode() == 1062) {
                    throw new ApiException(ErrorCode.CONFLICT, "该时间已记录过此地点");
                }
                throw ex;
            }
            return tripVisitDao.findById(conn, tripId, visitId);
        });
    }

    public void delete(long tripId, int visitId, long currentUserId) throws SQLException {
        tripService.requireMember(tripId, currentUserId);
        validateVisitId(visitId);
        transactionRunner.executeWithoutResult(conn -> {
            lockTripForMember(conn, tripId, currentUserId);
            try {
                if (tripVisitDao.delete(conn, tripId, visitId) == 0) {
                    throw new ApiException(ErrorCode.NOT_FOUND, "到访记录不存在");
                }
            } catch (SQLException ex) {
                // 照片或游记的 RESTRICT 外键拒绝删除时，MySQL 可能返回通用错误 1217 或详细错误 1451。
                if (ex.getErrorCode() == 1217 || ex.getErrorCode() == 1451) {
                    throw new ApiException(ErrorCode.CONFLICT, "该到访记录仍有关联照片或游记，请先处理后再删除");
                }
                throw ex;
            }
        });
    }

    private void lockTripForMember(Connection conn, long tripId, long currentUserId) throws SQLException {
        // 与照片写入保持相同的加锁顺序，在事务内再次确认成员身份。
        if (!tripVisitDao.lockTrip(conn, tripId)) {
            throw new ApiException(ErrorCode.NOT_FOUND, "旅行不存在");
        }
        if (!tripVisitDao.isActiveMember(conn, tripId, currentUserId)) {
            throw new ApiException(ErrorCode.FORBIDDEN, "没有权限操作这趟旅行");
        }
    }

    private void validateTimelineDate(LocalDate date) {
        if (date != null && (date.getYear() < 1000 || date.getYear() > 9999)) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "日期年份须在 1000 至 9999 之间");
        }
    }

    private void validateVisitId(int visitId) {
        if (visitId <= 0) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "到访编号必须为正数");
        }
    }

    private TripVisitRequest validateRequest(TripVisitRequest body) {
        if (body.regionId() == null || body.regionId() <= 0) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "地区编号必须为正数");
        }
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

        return new TripVisitRequest(body.regionId(), name, visitedAt);
    }

    private int resolveLocation(Connection conn, long tripId, TripVisitRequest request) throws SQLException {
        if (!tripVisitDao.includesDate(conn, tripId, request.visitedAt().toLocalDate())) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "到访日期必须在旅行期间内");
        }
        if (!locationDao.existsRegion(conn, request.regionId())) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "地区不存在");
        }
        return locationDao.findOrCreate(conn, request.regionId(), request.locationName()).locationId();
    }
}
