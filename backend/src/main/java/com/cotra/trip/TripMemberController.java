package com.cotra.trip;

import java.sql.SQLException;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.cotra.auth.LoginUser;
import com.cotra.trip.dto.TripMemberRequest;
import com.cotra.trip.dto.TripMemberResponse;

@RestController
@RequestMapping("/api/trips/{tripId}/members")
public class TripMemberController {
    private final TripMemberService tripMemberService;

    public TripMemberController(TripMemberService tripMemberService) {
        this.tripMemberService = tripMemberService;
    }

    @GetMapping
    public ResponseEntity<List<TripMemberResponse>> list(
            @PathVariable("tripId") long tripId,
            @LoginUser long currentUserId) throws SQLException {
        return ResponseEntity.ok(tripMemberService.listMembers(tripId, currentUserId));
    }

    @PostMapping
    public ResponseEntity<List<TripMemberResponse>> add(
            @PathVariable("tripId") long tripId,
            @RequestBody TripMemberRequest body,
            @LoginUser long currentUserId) throws SQLException {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(tripMemberService.addMember(tripId, currentUserId, body.username()));
    }

    @DeleteMapping("/{userId}")
    public ResponseEntity<Void> remove(
            @PathVariable("tripId") long tripId,
            @PathVariable("userId") long targetUserId,
            @LoginUser long currentUserId) throws SQLException {
        tripMemberService.removeMember(tripId, currentUserId, targetUserId);
        return ResponseEntity.noContent().build();
    }
}
