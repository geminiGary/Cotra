package com.cotra.trip;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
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
import com.cotra.trip.dto.TripRequest;
import com.cotra.trip.dto.TripResponse;
import com.cotra.trip.dto.TripSummaryResponse;


@RestController
@RequestMapping("/api/trips")
public class TripController {
    private final TripService tripService;

    public TripController(TripService tripService) {
        this.tripService = tripService;
    }

    @GetMapping("/{tripId}")
    public ResponseEntity<TripResponse> getById(
            @PathVariable("tripId") long tripId,
            @LoginUser long currentUserId) throws SQLException {
        Trip trip = tripService.getById(tripId, currentUserId);
        return ResponseEntity.ok(TripResponse.from(trip));
    }

    @GetMapping
    public ResponseEntity<List<TripSummaryResponse>> listMyTrips(
            @RequestParam(name = "role", required = false) String role,
            @RequestParam(name = "keyword", required = false) String keyword,
            @RequestParam(name = "startDate", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(name = "endDate", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @LoginUser long currentUserId) throws SQLException {
        return ResponseEntity.ok(tripService.listMyTrips(currentUserId, role, keyword, startDate, endDate));
    }

    @PostMapping
    public ResponseEntity<TripResponse> create(
            @RequestBody TripRequest body,
            @LoginUser long currentUserId) throws SQLException {
        Trip trip = tripService.create(
                currentUserId,
                body.title(),
                body.startTime(),
                body.endTime(),
                body.description()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(TripResponse.from(trip));
    }

    @PutMapping("/{tripId}")
    public ResponseEntity<TripResponse> update(
            @PathVariable("tripId") long tripId,
            @RequestBody TripRequest body,
            @LoginUser long currentUserId) throws SQLException {
        Trip trip = tripService.update(
                tripId,
                currentUserId,
                body.title(),
                body.startTime(),
                body.endTime(),
                body.description()
        );
        return ResponseEntity.ok(TripResponse.from(trip));
    }

    @DeleteMapping("/{tripId}")
    public ResponseEntity<Void> delete(
            @PathVariable("tripId") long tripId,
            @LoginUser long currentUserId) throws SQLException {
        tripService.delete(tripId, currentUserId);
        return ResponseEntity.noContent().build();
    }
}
