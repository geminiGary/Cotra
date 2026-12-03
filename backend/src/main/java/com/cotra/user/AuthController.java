package com.cotra.user;

import java.sql.SQLException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.cotra.common.AuthSession;
import com.cotra.common.CurrentUserId;
import com.cotra.user.dto.LoginRequest;
import com.cotra.user.dto.RegisterRequest;
import com.cotra.user.dto.UserResponse;

import jakarta.servlet.http.HttpServletRequest;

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
        long userId = authService.register(body.getUsername(), body.getPassword());
        User user = userService.getUserById(userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(new UserResponse(user));
    }

    @PostMapping("/login")
    public ResponseEntity<UserResponse> login(@RequestBody LoginRequest body, HttpServletRequest request) throws SQLException {
        User user = authService.login(body.getUsername(), body.getPassword());
        AuthSession.establish(request, user.getId());
        return ResponseEntity.ok(new UserResponse(user));
    }

    @GetMapping("/me")
    public ResponseEntity<UserResponse> me(@CurrentUserId long currentUserId) throws SQLException {
        User user = userService.getUserById(currentUserId);
        return ResponseEntity.ok(new UserResponse(user));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request) {
        AuthSession.invalidate(request);
        return ResponseEntity.noContent().build();
    }
}