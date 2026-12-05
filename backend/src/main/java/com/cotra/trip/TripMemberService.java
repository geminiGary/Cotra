package com.cotra.trip;

import java.sql.SQLException;
import java.util.List;

import org.springframework.stereotype.Service;

import com.cotra.common.ApiException;
import com.cotra.common.ErrorCode;
import com.cotra.trip.dto.TripMemberResponse;
import com.cotra.user.User;
import com.cotra.user.UserDao;

@Service
public class TripMemberService {
    private final TripService tripService;
    private final TripMemberDao tripMemberDao;
    private final UserDao userDao;

    public TripMemberService(TripService tripService, TripMemberDao tripMemberDao, UserDao userDao) {
        this.tripService = tripService;
        this.tripMemberDao = tripMemberDao;
        this.userDao = userDao;
    }

    public List<TripMemberResponse> listMembers(long tripId, long currentUserId) throws SQLException {
        tripService.requireMember(tripId, currentUserId);
        return tripMemberDao.listMembers(tripId);
    }

    public List<TripMemberResponse> addMember(long tripId, long currentUserId, String username) throws SQLException {
        tripService.requireOwner(tripId, currentUserId);

        if (username == null || username.strip().isEmpty()) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "请输入同伴用户名");
        }
        User targetUser = userDao.findByUsername(username.strip())
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "用户不存在"));

        try {
            tripMemberDao.insertMember(tripId, targetUser.getId(), "member");
        } catch (SQLException ex) {
            if (ex.getErrorCode() == 1062) {
                throw new ApiException(ErrorCode.CONFLICT, "该用户已是旅行成员");
            }
            throw ex;
        }
        return tripMemberDao.listMembers(tripId);
    }

    public void removeMember(long tripId, long currentUserId, long targetUserId) throws SQLException {
        tripService.requireMember(tripId, currentUserId);
        if (targetUserId <= 0) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "用户编号必须为正数");
        }
        if (currentUserId != targetUserId) {
            tripService.requireOwner(tripId, currentUserId);
        }

        String targetRole = tripMemberDao.findUserRole(tripId, targetUserId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "该用户不是旅行成员"));
        if ("owner".equals(targetRole)) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "不能移除旅行创建者");
        }

        if (tripMemberDao.deleteMember(tripId, targetUserId) == 0) {
            throw new ApiException(ErrorCode.NOT_FOUND, "该用户不是旅行成员");
        }
    }
}
