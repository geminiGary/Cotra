package com.cotra.trip;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.cotra.common.ApiException;
import com.cotra.common.ErrorCode;

@Service
public class TripService {
    private final TripDao tripDao;

    public TripService(TripDao tripDao) {
        this.tripDao = tripDao;
    }

    public Trip getById(long tripId, long currentUserId)
            throws SQLException {
        if (currentUserId <= 0) {
            throw new ApiException(ErrorCode.UNAUTHENTICATED);
        }
        if (tripId <= 0) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "旅行编号必须为正数");
        }
        Optional<Trip> optionalTrip = tripDao.findById(tripId);
        if (optionalTrip.isEmpty()) {
            throw new ApiException(ErrorCode.NOT_FOUND, "旅行不存在");
        }
        Trip trip = optionalTrip.get();
        if (trip.getCreatorId() != currentUserId) {
            throw new ApiException(ErrorCode.FORBIDDEN, "没有权限查看这趟旅行");
        }
        return trip;
    }

    public Trip create(long currentUserId, String title, LocalDateTime startTime, LocalDateTime endTime, String description) throws SQLException {
        if (currentUserId <= 0) {
            throw new ApiException(ErrorCode.UNAUTHENTICATED);
        }
        if (title == null) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "请输入旅行标题");
        }
        String normalizedTitle = title.strip();

        if (normalizedTitle.isEmpty()) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "旅行标题不能为空");
        }

        if (normalizedTitle.codePointCount(0, normalizedTitle.length()) > 100) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "旅行标题不能超过100个字符");
        }

        if (startTime == null) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "请选择开始时间");
        }
        if (endTime != null && endTime.isBefore(startTime)) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "结束时间不能早于开始时间");
        }
        String normalizedDescription = (description == null) ? null : description.strip();

        if (normalizedDescription != null) {
            if (normalizedDescription.isEmpty()) {
                normalizedDescription = null;
            } else if (normalizedDescription.codePointCount(0, normalizedDescription.length()) > 500) {
                throw new ApiException(ErrorCode.INVALID_INPUT, "旅行说明不能超过500个字符");
            }
        }

        long tripId = tripDao.insert(currentUserId, normalizedTitle, startTime, endTime, normalizedDescription);

        return getById(tripId, currentUserId);
    }

    public Trip update(
        long tripId,
        long currentUserId,
        String title,
        LocalDateTime startTime,
        LocalDateTime endTime,
        String description) throws SQLException {
        
        getById(tripId, currentUserId);

        if (title == null) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "请输入旅行标题");
        }
        String normalizedTitle = title.strip();

        if (normalizedTitle.isEmpty()) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "旅行标题不能为空");
        }

        if (normalizedTitle.codePointCount(0, normalizedTitle.length()) > 100) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "旅行标题不能超过100个字符");
        }

        if (startTime == null) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "请选择开始时间");
        }
        if (endTime != null && endTime.isBefore(startTime)) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "结束时间不能早于开始时间");
        }
        String normalizedDescription = (description == null) ? null : description.strip();

        if (normalizedDescription != null) {
            if (normalizedDescription.isEmpty()) {
                normalizedDescription = null;
            } else if (normalizedDescription.codePointCount(0, normalizedDescription.length()) > 500) {
                throw new ApiException(ErrorCode.INVALID_INPUT, "旅行说明不能超过500个字符");
            }
        }

        tripDao.update(tripId, currentUserId, normalizedTitle, startTime, endTime, normalizedDescription);
        return getById(tripId, currentUserId);
    }

    public void delete(long tripId, long currentUserId) throws SQLException {
        getById(tripId, currentUserId);

        int deleteRows = tripDao.delete(tripId, currentUserId);

        if (deleteRows == 0) {
            throw new ApiException(ErrorCode.NOT_FOUND, "旅行已不存在，请刷新列表");
        }
    }
}