package com.cotra.user;

import java.sql.SQLException;

import org.springframework.stereotype.Service;

import com.cotra.common.ApiException;

@Service
public class UserService {
    private final UserDao userDao;

    public UserService(UserDao userDao) {
        this.userDao = userDao;
    }

    public User updateNickname(long userId, String nickname)
        throws SQLException {
        if (nickname == null) {
            throw new ApiException("INVALID_INPUT", "请输入昵称");
        }

        String normalized = nickname.strip();

        if (normalized.isEmpty()) {
            throw new ApiException("INVALID_INPUT", "昵称不能为空");
        }

        if (normalized.codePointCount(0, normalized.length()) > 50) {
            throw new ApiException("INVALID_INPUT", "昵称不能超过50个字符");
        }

        userDao.updateNickname(userId, normalized);

        return userDao.findById(userId).orElseThrow(() -> new ApiException("UNAUTHENTICATED", "登录状态已失效"));
}
}
