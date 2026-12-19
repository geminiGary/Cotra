package com.cotra.trip;

import java.sql.SQLException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.cotra.auth.LoginUser;
import com.cotra.trip.dto.TripVisitRequest;
import com.cotra.trip.dto.TripVisitResponse;

@RestController
@RequestMapping("/api/trips/{tripId}/visits")
public class TripVisitController {
    private final TripVisitService tripVisitService;

    public TripVisitController(TripVisitService tripVisitService) {
        this.tripVisitService = tripVisitService;
    }

    @PostMapping
    public ResponseEntity<TripVisitResponse> create(
            @LoginUser long currentUserId,
            @PathVariable("tripId") long tripId,
            @RequestBody TripVisitRequest body) throws SQLException {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(tripVisitService.create(tripId, currentUserId, body));
    }
}
