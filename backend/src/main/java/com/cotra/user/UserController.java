package com.cotra.user;

import java.sql.SQLException;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.cotra.auth.LoginUser;
import com.cotra.user.dto.NicknameRequest;
import com.cotra.user.dto.UserResponse;

@RestController
@RequestMapping("/api/users")
public class UserController {
    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PatchMapping("/me/nickname")
    public ResponseEntity<UserResponse> updateNickname(
            @RequestBody NicknameRequest body,
            @LoginUser long currentUserId) throws SQLException {
        User user = userService.updateNickname(currentUserId, body.nickname());
        return ResponseEntity.ok(UserResponse.from(user));
    }
}