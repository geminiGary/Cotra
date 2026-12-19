package com.cotra.note;

import java.nio.charset.StandardCharsets;
import java.sql.Connection;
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
        TravelNoteRequest request = validateRequest(body);
        return transactionRunner.execute(conn -> {
            lockTripForMember(conn, tripId, currentUserId);
            lockTargetVisit(conn, tripId, request.visitId());
            int noteId = travelNoteDao.insert(conn, tripId, request.visitId(), currentUserId,
                    request.title(), request.content());
            return travelNoteDao.findById(conn, tripId, noteId);
        });
    }

    public TravelNoteResponse update(long tripId, int noteId, long currentUserId, TravelNoteRequest body)
            throws SQLException {
        tripService.requireMember(tripId, currentUserId);
        validateNoteId(noteId);
        TravelNoteRequest request = validateRequest(body);
        return transactionRunner.execute(conn -> {
            lockTripForMember(conn, tripId, currentUserId);
            requireAuthor(conn, tripId, noteId, currentUserId);
            // PUT 完整替换游记内容和归属，省略 visitId 或传 null 都表示移回整趟旅行。
            lockTargetVisit(conn, tripId, request.visitId());
            travelNoteDao.update(conn, tripId, noteId, currentUserId,
                    request.visitId(), request.title(), request.content());
            return travelNoteDao.findById(conn, tripId, noteId);
        });
    }

    public void delete(long tripId, int noteId, long currentUserId) throws SQLException {
        tripService.requireMember(tripId, currentUserId);
        validateNoteId(noteId);
        transactionRunner.executeWithoutResult(conn -> {
            lockTripForMember(conn, tripId, currentUserId);
            requireAuthor(conn, tripId, noteId, currentUserId);
            if (travelNoteDao.delete(conn, tripId, noteId, currentUserId) == 0) {
                throw new ApiException(ErrorCode.NOT_FOUND, "游记不存在");
            }
        });
    }

    private void lockTripForMember(Connection conn, long tripId, long currentUserId) throws SQLException {
        // 与到访和照片写入保持相同的加锁顺序，先锁定旅行，再复核成员身份。
        if (!tripVisitDao.lockTrip(conn, tripId)) {
            throw new ApiException(ErrorCode.NOT_FOUND, "旅行不存在");
        }
        if (!tripVisitDao.isActiveMember(conn, tripId, currentUserId)) {
            throw new ApiException(ErrorCode.FORBIDDEN, "仅旅行成员可以操作游记");
        }
    }

    private void requireAuthor(Connection conn, long tripId, int noteId, long currentUserId) throws SQLException {
        long authorId = travelNoteDao.lockAuthorId(conn, tripId, noteId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "游记不存在"));
        if (authorId != currentUserId) {
            throw new ApiException(ErrorCode.FORBIDDEN, "只能操作自己撰写的游记");
        }
    }

    private void lockTargetVisit(Connection conn, long tripId, Integer visitId) throws SQLException {
        if (visitId != null && !tripVisitDao.lockVisit(conn, tripId, visitId)) {
            throw new ApiException(ErrorCode.NOT_FOUND, "到访记录不存在");
        }
    }

    private void validateNoteId(int noteId) {
        if (noteId <= 0) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "游记编号必须为正数");
        }
    }

    private TravelNoteRequest validateRequest(TravelNoteRequest body) {
        validateVisitId(body.visitId());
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

        return new TravelNoteRequest(body.visitId(), title, content);
    }

    private void validateVisitId(Integer visitId) {
        if (visitId != null && visitId <= 0) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "到访编号必须为正数");
        }
    }
}
