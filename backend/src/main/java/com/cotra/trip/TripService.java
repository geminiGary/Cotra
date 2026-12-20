package com.cotra.trip;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.cotra.common.ApiException;
import com.cotra.common.ErrorCode;
import com.cotra.common.TransactionRunner;
import com.cotra.note.TravelNoteDao;
import com.cotra.photo.PhotoDao;
import com.cotra.photo.PhotoStorageService;
import com.cotra.trip.dto.TripSummaryResponse;

@Service
public class TripService {
    private static final Logger log = LoggerFactory.getLogger(TripService.class);
    private final TripDao tripDao;
    private final TripMemberDao tripMemberDao;
    private final TripVisitDao tripVisitDao;
    private final PhotoDao photoDao;
    private final PhotoStorageService photoStorageService;
    private final TravelNoteDao travelNoteDao;
    private final TransactionRunner transactionRunner;

    public TripService(TripDao tripDao, TripMemberDao tripMemberDao, TripVisitDao tripVisitDao,
            PhotoDao photoDao, PhotoStorageService photoStorageService,
            TravelNoteDao travelNoteDao, TransactionRunner transactionRunner) {
        this.tripDao = tripDao;
        this.tripMemberDao = tripMemberDao;
        this.tripVisitDao = tripVisitDao;
        this.photoDao = photoDao;
        this.photoStorageService = photoStorageService;
        this.travelNoteDao = travelNoteDao;
        this.transactionRunner = transactionRunner;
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
        return transactionRunner.execute(conn -> requireOwner(conn, tripId, currentUserId, false));
    }

    private Trip requireOwner(Connection conn, long tripId, long currentUserId, boolean forUpdate)
            throws SQLException {
        if (currentUserId <= 0) {
            throw new ApiException(ErrorCode.UNAUTHENTICATED);
        }
        if (tripId <= 0) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "旅行编号必须为正数");
        }
        Trip trip = tripDao.findById(conn, tripId, forUpdate)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "旅行不存在"));
        String role = tripMemberDao.findUserRole(conn, tripId, currentUserId)
                .orElseThrow(() -> new ApiException(ErrorCode.FORBIDDEN, "没有权限操作这趟旅行"));
        if (trip.getCreatorId() != currentUserId || !"owner".equals(role)) {
            throw new ApiException(ErrorCode.FORBIDDEN, "只有旅行创建者才能执行此操作");
        }
        return trip;
    }

    public List<TripSummaryResponse> listMyTrips(
            long currentUserId, String role, String keyword,
            LocalDate startDate, LocalDate endDate) throws SQLException {
        if (currentUserId <= 0) {
            throw new ApiException(ErrorCode.UNAUTHENTICATED);
        }
        String normalizedRole = (role == null || role.isBlank()) ? "all" : role.strip().toLowerCase(Locale.ROOT);
        if (!"all".equals(normalizedRole) && !"owner".equals(normalizedRole) && !"member".equals(normalizedRole)) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "角色筛选仅支持 all、owner 或 member");
        }
        validateDateRange(startDate);
        validateDateRange(endDate);
        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "查询开始日期不能晚于结束日期");
        }
        String cleanKeyword = (keyword == null || keyword.isBlank()) ? null : keyword.strip();
        return tripMemberDao.listTripsByUser(currentUserId, normalizedRole, cleanKeyword, startDate, endDate);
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
        return transactionRunner.execute(conn -> {
            Trip trip = requireOwner(conn, tripId, currentUserId, true);
            validateTrip(title, startTime, endTime, description);
            LocalDate start = startTime.toLocalDate();
            LocalDate end = endTime.toLocalDate();
            // 和到访新增、修改使用相同的旅行行锁，首尾两天都包含全天。
            if (!start.equals(trip.getStartTime().toLocalDate()) || !end.equals(trip.getEndTime().toLocalDate())) {
                tripVisitDao.findVisitDates(conn, tripId).ifPresent(dates -> {
                    if (start.isAfter(dates.first()) || end.isBefore(dates.last())) {
                        throw new ApiException(ErrorCode.CONFLICT, "已有到访日期为 " + dates.first()
                                + " 至 " + dates.last() + "，请扩大旅行日期范围或先调整到访记录");
                    }
                });
            }
            String cleanDesc = (description == null || description.isBlank()) ? null : description.strip();
            tripDao.update(conn, tripId, currentUserId, title.strip(), startTime, endTime, cleanDesc);
            return tripDao.findById(conn, tripId, false)
                    .orElseThrow(() -> new SQLException("未查到刚更新的旅行"));
        });
    }

    public void delete(long tripId, long currentUserId) throws SQLException {
        List<String> paths = transactionRunner.execute(conn -> {
            requireOwner(conn, tripId, currentUserId, true);
            // 图文引用到访的外键是 RESTRICT，先清除本趟图文，再级联删除到访和账本。
            List<String> files = photoDao.deleteByTripId(conn, tripId);
            travelNoteDao.deleteByTripId(conn, tripId);
            if (tripDao.delete(conn, tripId, currentUserId) != 1) {
                throw new ApiException(ErrorCode.CONFLICT, "旅行状态已变化，请刷新后重试");
            }
            return files;
        });

        // 数据库已经提交。单个文件清理失败时保留重试所需的信息，继续清理其余文件。
        for (String path : paths) {
            try {
                photoStorageService.delete(Math.toIntExact(tripId), path);
            } catch (RuntimeException ex) {
                log.warn("旅行照片清理待重试 tripId={} filePath={}", tripId, path, ex);
            }
        }
    }

    private void validateDateRange(LocalDate date) {
        if (date != null && (date.getYear() < 1000 || date.getYear() > 9999)) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "日期年份须在 1000 至 9999 之间");
        }
    }

    private void validateTrip(String title, LocalDateTime startTime, LocalDateTime endTime, String description) {
        if (title == null || title.isBlank() || title.strip().length() > 100) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "旅行标题需为 1-100 个字符");
        }
        if (startTime == null) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "开始时间不能为空");
        }
        if (endTime == null) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "结束时间不能为空");
        }
        validateDateRange(startTime.toLocalDate());
        validateDateRange(endTime.toLocalDate());
        if (endTime.isBefore(startTime)) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "结束时间不能早于开始时间");
        }
        if (description != null && description.strip().length() > 500) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "旅行说明不能超过 500 个字符");
        }
    }
}
