package com.cotra.user;

import java.sql.SQLException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.cotra.auth.dto.UserResponse;
import com.cotra.user.dto.UpdateNicknameRequest;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

@RestController 
@RequestMapping ("/api/users")
public class UserController {
    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PatchMapping ("/me/nickname")
    public ResponseEntity<UserResponse> updateNickname(@RequestBody UpdateNicknameRequest body, HttpServletRequest request) throws SQLException {
        HttpSession session = request.getSession(false);

        if (session == null || !(session.getAttribute("userId") instanceof Long userId)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        User user = userService.updateNickname(userId, body.getNickname());
        
        return ResponseEntity.ok(new UserResponse(user.getId(), user.getUsername(), user.getNickname(), user.getCreatedAt()));
    }
}
