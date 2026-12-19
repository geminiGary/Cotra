package com.cotra.note;

import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.List;

import org.springframework.stereotype.Service;

import com.cotra.common.ApiException;
import com.cotra.common.ErrorCode;
import com.cotra.common.TransactionRunner;
import com.cotra.note.dto.TravelNoteRequest;
import com.cotra.note.dto.TravelNoteResponse;
import com.cotra.trip.TripService;
import com.cotra.trip.TripVisitDao;

@Service
public class TravelNoteService {
    private static final int MAX_CONTENT_BYTES = 16_777_215; // MySQL MEDIUMTEXT

    private final TripService tripService;
    private final TripVisitDao tripVisitDao;
    private final TravelNoteDao travelNoteDao;
    private final TransactionRunner transactionRunner;

    public TravelNoteService(TripService tripService, TripVisitDao tripVisitDao,
            TravelNoteDao travelNoteDao, TransactionRunner transactionRunner) {
        this.tripService = tripService;
        this.tripVisitDao = tripVisitDao;
        this.travelNoteDao = travelNoteDao;
        this.transactionRunner = transactionRunner;
    }

    public List<TravelNoteResponse> list(long tripId, long currentUserId, Integer visitId,
            Long authorId, boolean tripOnly) throws SQLException {
        tripService.requireMember(tripId, currentUserId);
        validateVisitId(visitId);
        if (authorId != null && authorId <= 0) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "作者编号必须为正数");
        }
        if (tripOnly && visitId != null) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "仅查询整趟旅行的游记时不能指定到访记录");
        }

        return transactionRunner.execute(conn -> {
            // 只要求查询者仍是旅行成员，已退出成员写过的游记仍可按作者筛选。
            if (!tripVisitDao.isActiveMember(conn, tripId, currentUserId)) {
                throw new ApiException(ErrorCode.FORBIDDEN, "仅旅行成员可以查看游记");
            }
            if (visitId != null && !travelNoteDao.visitExists(conn, tripId, visitId)) {
                throw new ApiException(ErrorCode.NOT_FOUND, "到访记录不存在");
            }
            return travelNoteDao.listByTrip(conn, tripId, visitId, authorId, tripOnly);
        });
    }

    public TravelNoteResponse create(long tripId, long currentUserId, TravelNoteRequest body)
            throws SQLException {
        tripService.requireMember(tripId, currentUserId);
        Integer visitId = body.visitId();
        validateVisitId(visitId);
        String title = body.title() == null ? "" : body.title().strip();
        if (title.isEmpty() || title.codePointCount(0, title.length()) > 150) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "游记标题需为 1-150 个字符");
        }
        String content = body.content();
        if (content == null || content.isBlank()) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "游记正文不能为空");
        }
        if (content.getBytes(StandardCharsets.UTF_8).length > MAX_CONTENT_BYTES) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "游记正文超过数据库长度限制");
        }

        return transactionRunner.execute(conn -> {
            // 与到访修改、删除使用相同的加锁顺序，写入前再次确认成员身份和到访归属。
            if (!tripVisitDao.lockTrip(conn, tripId)) {
                throw new ApiException(ErrorCode.NOT_FOUND, "旅行不存在");
            }
            if (!tripVisitDao.isActiveMember(conn, tripId, currentUserId)) {
                throw new ApiException(ErrorCode.FORBIDDEN, "仅旅行成员可以添加游记");
            }
            if (visitId != null && !tripVisitDao.lockVisit(conn, tripId, visitId)) {
                throw new ApiException(ErrorCode.NOT_FOUND, "到访记录不存在");
            }
            int noteId = travelNoteDao.insert(conn, tripId, visitId, currentUserId, title, content);
            return travelNoteDao.findById(conn, tripId, noteId);
        });
    }

    private void validateVisitId(Integer visitId) {
        if (visitId != null && visitId <= 0) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "到访编号必须为正数");
        }
    }
}
