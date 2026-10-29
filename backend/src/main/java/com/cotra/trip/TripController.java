package com.cotra.trip;

import java.sql.SQLException;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.cotra.trip.dto.TripResponse;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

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
            HttpServletRequest request) throws SQLException {

        HttpSession session = request.getSession(false);
        Long currentUserId = null;

        if (session != null) {
            Object userId = session.getAttribute("userId");
            if (userId instanceof Long) {
                currentUserId = (Long) userId;
            }
        }

        Trip trip = tripService.getById(tripId, currentUserId);
        return ResponseEntity.ok(new TripResponse(trip));
    }
}