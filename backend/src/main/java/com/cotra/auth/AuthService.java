package com.cotra.auth;

import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.Optional;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.cotra.common.ApiException;
import com.cotra.user.User;
import com.cotra.user.UserDao;

@Service 
public class AuthService {
    private final UserDao userDao;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UserDao userDao, PasswordEncoder passwordEncoder) {
        this.userDao = userDao;
        this.passwordEncoder = passwordEncoder;
    }


    public long register(String username, String password) throws SQLException {
        String validUsername = normalizeUsername(username);
        validatePasswordInput(password);

        String passwordHash = passwordEncoder.encode(password);

        try {
            return userDao.insert(validUsername, passwordHash);
        } catch (SQLException exception) {
            if (exception.getErrorCode() == 1062) {
                throw new ApiException("USERNAME_TAKEN", "用户名已存在");
            }
            throw exception;
        }
    }

    public long login(String username, String password) throws SQLException {
        String validUsername = normalizeUsername(username);
        validatePasswordInput(password);

        Optional<User> optionalUser = userDao.findByUsername(validUsername);
        if (optionalUser.isEmpty()) {
            throw new ApiException("INVALID_CREDENTIALS", "用户不存在");
        }

        User user = optionalUser.get();
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new ApiException("INVALID_CREDENTIALS", "密码错误");
        }

        return user.getId();
    }

    public User getUserById(long id) throws SQLException {
        Optional<User> optionalUser = userDao.findById(id);
        if (optionalUser.isEmpty()) {
            throw new ApiException("INVALID_CREDENTIALS", "用户不存在");
        }
        return optionalUser.get();
    }

    private String normalizeUsername(String username) {
        if (username == null) {
            throw new ApiException("INVALID_INPUT", "用户名不合法");
        }

        String normalizedUsername = username.strip();
        if (normalizedUsername.isEmpty()) {
            throw new ApiException("INVALID_INPUT", "用户名不合法");
        }

        if (normalizedUsername.codePointCount(0, normalizedUsername.length()) > 50) {
            throw new ApiException("INVALID_INPUT", "用户名过长");
        }

        return normalizedUsername;
    }

    private void validatePasswordInput(String password) {
        if (password == null || password.isEmpty()) {
            throw new ApiException("INVALID_INPUT", "密码错误");
        }

        if (password.getBytes(StandardCharsets.UTF_8).length > 72 || password.getBytes(StandardCharsets.UTF_8).length < 4) {
            throw new ApiException("INVALID_INPUT", "密码长度不符合");
        }
    }
}
