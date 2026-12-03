package com.cotra.user;

import java.sql.SQLException;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.cotra.common.ApiException;
import com.cotra.common.ErrorCode;

@Service
public class UserService {
    private final UserDao userDao;

    public UserService(UserDao userDao) {
        this.userDao = userDao;
    }

    public User getUserById(long id) throws SQLException {
        Optional<User> optionalUser = userDao.findById(id);
        if (optionalUser.isEmpty()) {
            throw new ApiException(ErrorCode.NOT_FOUND, "用户不存在");
        }
        return optionalUser.get();
    }

    public User updateNickname(long userId, String nickname)
        throws SQLException {
        if (nickname == null) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "请输入昵称");
        }

        String normalized = nickname.strip();

        if (normalized.isEmpty()) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "昵称不能为空");
        }

        if (normalized.codePointCount(0, normalized.length()) > 50) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "昵称不能超过50个字符");
        }

        userDao.updateNickname(userId, normalized);

        return userDao.findById(userId).orElseThrow(() -> new ApiException(ErrorCode.UNAUTHENTICATED, "登录状态已失效"));
    }
}
