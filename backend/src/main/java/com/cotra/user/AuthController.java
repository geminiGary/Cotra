package com.cotra.user;

import java.sql.SQLException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.cotra.common.ApiException;
import com.cotra.user.dto.LoginRequest;
import com.cotra.user.dto.RegisterRequest;
import com.cotra.user.dto.UserResponse;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

@RestController 
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;
    private final UserService userService;

    public AuthController(AuthService authService, UserService userService) {
        this.authService = authService;
        this.userService = userService;
    }

    @PostMapping("/register")
    public ResponseEntity<UserResponse> register(@RequestBody RegisterRequest body) throws SQLException {
        String username = body.getUsername();
        String password = body.getPassword();

        long userId = authService.register(username, password);
        User user = userService.getUserById(userId);
        UserResponse userResponse = new UserResponse(user);

        return ResponseEntity.status(HttpStatus.CREATED).body(userResponse);
    }

    @PostMapping ("/login")
    public ResponseEntity<UserResponse> login(@RequestBody LoginRequest body, HttpServletRequest request) throws SQLException {
        String username = body.getUsername();
        String password = body.getPassword();

        User user = authService.login(username, password);
        HttpSession session = request.getSession(true);
        request.changeSessionId();
        session.setAttribute("userId", user.getId());

        UserResponse userResponse = new UserResponse(user);

        return ResponseEntity.ok(userResponse);
    }

    @GetMapping("/me")
    public ResponseEntity<UserResponse> me(HttpServletRequest request) throws SQLException {
        HttpSession session = request.getSession(false);
        if (session == null || !(session.getAttribute("userId") instanceof Long userId)) {
            throw new ApiException("UNAUTHENTICATED", "请先登录");
        }

        try {
            User user = userService.getUserById(userId);
            return ResponseEntity.ok(new UserResponse(user));
        } catch (ApiException exception) {
            if ("USER_NOT_FOUND".equals(exception.getCode())) {
                session.invalidate();
                throw new ApiException("UNAUTHENTICATED", "登录状态已失效");
            }
            throw exception;
        }
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }

        return ResponseEntity.noContent().build();
    }
}
