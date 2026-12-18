package com.cotra.trip;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;

import com.cotra.common.ApiException;
import com.cotra.common.ErrorCode;
import com.cotra.trip.dto.TripSummaryResponse;

@Service
public class TripService {
    private final TripDao tripDao;
    private final TripMemberDao tripMemberDao;

    public TripService(TripDao tripDao, TripMemberDao tripMemberDao) {
        this.tripDao = tripDao;
        this.tripMemberDao = tripMemberDao;
    }

    public Trip requireMember(long tripId, long currentUserId) throws SQLException {
        if (currentUserId <= 0) {
            throw new ApiException(ErrorCode.UNAUTHENTICATED);
        }
        if (tripId <= 0) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "旅行编号必须为正数");
        }
        Trip trip = tripDao.findById(tripId).orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "旅行不存在"));
        if (tripMemberDao.findUserRole(tripId, currentUserId).isEmpty()) {
            throw new ApiException(ErrorCode.FORBIDDEN, "没有权限访问这趟旅行");
        }
        return trip;
    }

    public Trip requireOwner(long tripId, long currentUserId) throws SQLException {
        if (currentUserId <= 0) {
            throw new ApiException(ErrorCode.UNAUTHENTICATED);
        }
        if (tripId <= 0) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "旅行编号必须为正数");
        }
        Trip trip = tripDao.findById(tripId).orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "旅行不存在"));
        String role = tripMemberDao.findUserRole(tripId, currentUserId).orElseThrow(() -> new ApiException(ErrorCode.FORBIDDEN, "没有权限操作这趟旅行"));
        if (!"owner".equals(role)) {
            throw new ApiException(ErrorCode.FORBIDDEN, "只有旅行创建者才能执行此操作");
        }
        return trip;
    }

    public List<TripSummaryResponse> listMyTrips(long currentUserId, String role) throws SQLException {
        if (currentUserId <= 0) {
            throw new ApiException(ErrorCode.UNAUTHENTICATED);
        }
        String normalizedRole = (role == null || role.isBlank()) ? "all" : role.strip().toLowerCase();
        if (!"all".equals(normalizedRole) && !"owner".equals(normalizedRole) && !"member".equals(normalizedRole)) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "角色筛选仅支持 all、owner 或 member");
        }
        return tripMemberDao.listTripsByUser(currentUserId, normalizedRole);
    }

    public Trip getById(long tripId, long currentUserId) throws SQLException {
        return requireMember(tripId, currentUserId);
    }

    public Trip create(
            long currentUserId,
            String title,
            LocalDateTime startTime,
            LocalDateTime endTime,
            String description) throws SQLException {
        if (currentUserId <= 0) {
            throw new ApiException(ErrorCode.UNAUTHENTICATED);
        }
        validateTrip(title, startTime, endTime, description);
        String cleanTitle = title.strip();
        String cleanDesc = (description == null || description.isBlank()) ? null : description.strip();

        long tripId = tripDao.insert(currentUserId, cleanTitle, startTime, endTime, cleanDesc);
        return getById(tripId, currentUserId);
    }

    public Trip update(
            long tripId,
            long currentUserId,
            String title,
            LocalDateTime startTime,
            LocalDateTime endTime,
            String description) throws SQLException {
        requireOwner(tripId, currentUserId);
        validateTrip(title, startTime, endTime, description);
        String cleanTitle = title.strip();
        String cleanDesc = (description == null || description.isBlank()) ? null : description.strip();

        tripDao.update(tripId, currentUserId, cleanTitle, startTime, endTime, cleanDesc);
        return getById(tripId, currentUserId);
    }

    public void delete(long tripId, long currentUserId) throws SQLException {
        requireOwner(tripId, currentUserId);

        int deletedRows = tripDao.delete(tripId, currentUserId);
        if (deletedRows == 0) {
            throw new ApiException(ErrorCode.NOT_FOUND, "旅行已不存在，请刷新列表");
        }
    }

    private void validateTrip(String title, LocalDateTime startTime, LocalDateTime endTime, String description) {
        if (title == null || title.isBlank() || title.strip().length() > 100) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "旅行标题需为 1-100 个字符");
        }
        if (startTime == null || (endTime != null && endTime.isBefore(startTime))) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "开始时间必填且结束时间不能早于开始时间");
        }
        if (description != null && description.strip().length() > 500) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "旅行说明不能超过 500 个字符");
        }
    }
}