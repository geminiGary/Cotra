package com.cotra.trip;

import java.sql.SQLException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.cotra.common.CurrentUserId;
import com.cotra.trip.dto.CreateTripRequest;
import com.cotra.trip.dto.TripResponse;
import com.cotra.trip.dto.UpdateTripRequest;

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
            @CurrentUserId long currentUserId) throws SQLException {
        Trip trip = tripService.getById(tripId, currentUserId);
        return ResponseEntity.ok(new TripResponse(trip));
    }

    @PostMapping
    public ResponseEntity<TripResponse> create(
            @RequestBody CreateTripRequest body,
            @CurrentUserId long currentUserId) throws SQLException {
        Trip trip = tripService.create(
                currentUserId,
                body.getTitle(),
                body.getStartTime(),
                body.getEndTime(),
                body.getDescription()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(new TripResponse(trip));
    }

    @PutMapping("/{tripId}")
    public ResponseEntity<TripResponse> update(
            @PathVariable("tripId") long tripId,
            @RequestBody UpdateTripRequest body,
            @CurrentUserId long currentUserId) throws SQLException {
        Trip trip = tripService.update(
                tripId,
                currentUserId,
                body.getTitle(),
                body.getStartTime(),
                body.getEndTime(),
                body.getDescription()
        );
        return ResponseEntity.ok(new TripResponse(trip));
    }

    @DeleteMapping("/{tripId}")
    public ResponseEntity<Void> delete(
            @PathVariable("tripId") long tripId,
            @CurrentUserId long currentUserId) throws SQLException {
        tripService.delete(tripId, currentUserId);
        return ResponseEntity.noContent().build();
    }
}