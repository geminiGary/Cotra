package com.cotra.trip;

import java.sql.SQLException;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.cotra.auth.LoginUser;
import com.cotra.common.ApiException;
import com.cotra.common.ErrorCode;
import com.cotra.trip.dto.TripVisitRequest;
import com.cotra.trip.dto.TripVisitResponse;

@RestController
@RequestMapping("/api/trips/{tripId}/visits")
public class TripVisitController {
    private final TripVisitService tripVisitService;

    public TripVisitController(TripVisitService tripVisitService) {
        this.tripVisitService = tripVisitService;
    }

    @GetMapping
    public ResponseEntity<List<TripVisitResponse>> list(
            @LoginUser long currentUserId,
            @PathVariable("tripId") long tripId) throws SQLException {
        return ResponseEntity.ok(tripVisitService.listVisits(tripId, currentUserId));
    }

    @PostMapping
    public ResponseEntity<TripVisitResponse> create(
            @LoginUser long currentUserId,
            @PathVariable("tripId") long tripId,
            @RequestBody TripVisitRequest body) throws SQLException {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(tripVisitService.create(tripId, currentUserId, body));
    }

    @PutMapping("/{visitId}")
    public ResponseEntity<TripVisitResponse> update(
            @LoginUser long currentUserId,
            @PathVariable("tripId") long tripId,
            @PathVariable("visitId") int visitId,
            @RequestBody TripVisitRequest body) throws SQLException {
        return ResponseEntity.ok(tripVisitService.update(tripId, visitId, currentUserId, body));
    }

    @DeleteMapping("/{visitId}")
    public ResponseEntity<Void> delete(
            @LoginUser long currentUserId,
            @PathVariable("tripId") long tripId,
            @PathVariable("visitId") int visitId,
            @RequestParam(name = "detachDepartedNotes", required = false) List<String> flags)
            throws SQLException {
        // 归档他人的游记需要明确确认，拒绝空值、重复参数或含糊的布尔值。
        boolean confirmed = List.of("true").equals(flags);
        if (flags != null && !confirmed && !List.of("false").equals(flags)) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "detachDepartedNotes 只能提交一次，值为 true 或 false");
        }
        tripVisitService.delete(tripId, visitId, currentUserId, confirmed);
        return ResponseEntity.noContent().build();
    }
}
