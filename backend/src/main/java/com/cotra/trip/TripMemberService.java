package com.cotra.trip;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import org.springframework.stereotype.Service;

import com.cotra.common.ApiException;
import com.cotra.common.ErrorCode;
import com.cotra.common.TransactionRunner;
import com.cotra.expense.ExpenseDao;
import com.cotra.trip.dto.TripMemberResponse;

@Service
public class TripMemberService {
    private final TripService tripService;
    private final TripDao tripDao;
    private final TripMemberDao tripMemberDao;
    private final ExpenseDao expenseDao;
    private final TransactionRunner transactionRunner;

    public TripMemberService(TripService tripService, TripDao tripDao, TripMemberDao tripMemberDao,
            ExpenseDao expenseDao, TransactionRunner transactionRunner) {
        this.tripService = tripService;
        this.tripDao = tripDao;
        this.tripMemberDao = tripMemberDao;
        this.expenseDao = expenseDao;
        this.transactionRunner = transactionRunner;
    }

    public List<TripMemberResponse> listMembers(long tripId, long currentUserId) throws SQLException {
        tripService.requireMember(tripId, currentUserId);
        return tripMemberDao.listMembers(tripId);
    }

    public List<TripMemberResponse> addMember(long tripId, long currentUserId, String username) throws SQLException {
        tripService.requireOwner(tripId, currentUserId);

        if (username == null || username.isBlank()) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "请输入同伴用户名");
        }

        try {
            if (tripMemberDao.insertMemberByUsername(tripId, username.strip()) == 0) {
                throw new ApiException(ErrorCode.NOT_FOUND, "用户不存在");
            }
        } catch (SQLException ex) {
            if (ex.getErrorCode() == 1062) {
                throw new ApiException(ErrorCode.CONFLICT, "该用户已是旅行成员");
            }
            throw ex;
        }
        return tripMemberDao.listMembers(tripId);
    }

    public void removeMember(long tripId, long currentUserId, long targetUserId) throws SQLException {
        if (currentUserId <= 0) {
            throw new ApiException(ErrorCode.UNAUTHENTICATED);
        }
        if (tripId <= 0) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "旅行编号必须为正数");
        }
        if (targetUserId <= 0) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "用户编号必须为正数");
        }

        // 与记账和结算按相同顺序锁旅行，检查和删除使用同一连接。
        transactionRunner.executeWithoutResult(Connection.TRANSACTION_READ_COMMITTED, conn -> {
            Trip trip = tripDao.findById(conn, tripId, true)
                    .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "旅行不存在"));
            String role = tripMemberDao.findUserRole(conn, tripId, currentUserId)
                    .orElseThrow(() -> new ApiException(ErrorCode.FORBIDDEN, "没有权限操作这趟旅行"));
            boolean leaving = currentUserId == targetUserId;
            if (!leaving && (currentUserId != trip.getCreatorId() || !"owner".equals(role))) {
                throw new ApiException(ErrorCode.FORBIDDEN, "只有旅行创建者可以移除同伴");
            }
            String targetRole = leaving ? role : tripMemberDao.findUserRole(conn, tripId, targetUserId)
                    .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "该用户不是旅行成员"));
            if (targetUserId == trip.getCreatorId() || "owner".equals(targetRole)) {
                throw new ApiException(ErrorCode.INVALID_INPUT, "不能移除旅行创建者");
            }
            if (expenseDao.hasUnsettledParticipation(conn, tripId, targetUserId)) {
                throw new ApiException(ErrorCode.CONFLICT, leaving
                        ? "你还有未结算的垫付或分摊，请先结算再退出旅行"
                        : "该同伴还有未结算的垫付或分摊，请先结算再移除");
            }
            if (tripMemberDao.deleteMember(conn, tripId, targetUserId) == 0) {
                throw new ApiException(ErrorCode.NOT_FOUND, "该用户不是旅行成员");
            }
        });
    }
}
