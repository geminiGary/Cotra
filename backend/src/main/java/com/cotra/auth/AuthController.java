package com.cotra.auth;

import java.sql.SQLException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.cotra.auth.dto.LoginRequest;
import com.cotra.auth.dto.RegisterRequest;
import com.cotra.auth.dto.UserResponse;
import com.cotra.user.User;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

@RestController 
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<UserResponse> register(@RequestBody RegisterRequest body) throws SQLException {
        String username = body.getUsername();
        String password = body.getPassword();

        long userId = authService.register(username, password);
        User user = authService.getUserById(userId);
        UserResponse userResponse = new UserResponse(user.getId(), user.getUsername(), user.getNickname(), user.getCreatedAt());

        return ResponseEntity.status(HttpStatus.CREATED).body(userResponse);
    }

    @PostMapping ("/login")
    public ResponseEntity<UserResponse> login(@RequestBody LoginRequest body, HttpServletRequest request) throws SQLException {
        String username = body.getUsername();
        String password = body.getPassword();

        long userId = authService.login(username, password);
        HttpSession session = request.getSession(true);
        request.changeSessionId();
        session.setAttribute("userId", userId);

        User user = authService.getUserById(userId);
        UserResponse userResponse = new UserResponse(user.getId(), user.getUsername(), user.getNickname(), user.getCreatedAt());

        return ResponseEntity.ok(userResponse);
    }

    @GetMapping("/me")
    public ResponseEntity<UserResponse> me(HttpServletRequest request) throws SQLException {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        Object userId = session.getAttribute("userId");
        if (!(userId instanceof Long)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        User user = authService.getUserById((long) userId);
        UserResponse userResponse = new UserResponse(user.getId(), user.getUsername(), user.getNickname(), user.getCreatedAt());

        return ResponseEntity.ok(userResponse);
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
