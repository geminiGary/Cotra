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

import com.cotra.common.ApiException;
import com.cotra.trip.dto.CreateTripRequest;
import com.cotra.trip.dto.TripResponse;
import com.cotra.trip.dto.UpdateTripRequest;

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

    @PostMapping 
    public ResponseEntity<TripResponse> create(
        @RequestBody CreateTripRequest body,
        HttpServletRequest request) throws SQLException {

        HttpSession session = request.getSession(false);
        if (session == null || !(session.getAttribute("userId") instanceof Long userId)) {
            throw new ApiException("UNAUTHENTICATED", "请先登录");
        } 

        Trip trip = tripService.create(
            userId,
            body.getTitle(),
            body.getStartTime(),
            body.getEndTime(),
            body.getDescription()
        );

        TripResponse tripResponse = new TripResponse(trip);

        return ResponseEntity.status(HttpStatus.CREATED).body(tripResponse);
    }

    @PutMapping ("/{tripId}")
    public ResponseEntity<TripResponse> update(
        @PathVariable ("tripId") long tripId,
        @RequestBody UpdateTripRequest body,
        HttpServletRequest request) throws SQLException {

        HttpSession session = request.getSession(false);
        if (session == null || !(session.getAttribute("userId") instanceof Long userId)) {
            throw new ApiException("UNAUTHENTICATED", "请先登录");
        }
        Long currentUserId = userId;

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

    @DeleteMapping ("/{tripId}")
    public ResponseEntity<Void> delete(
        @PathVariable("tripId") long tripId,
        HttpServletRequest request) throws SQLException {
        
        HttpSession session = request.getSession(false);
        if (session == null || !(session.getAttribute("userId") instanceof Long userId)) {
            throw new ApiException("UNAUTHENTICATED", "请先登录");
        }
        Long currentUserId = userId;
        
        tripService.delete(tripId, currentUserId);

        return ResponseEntity.noContent().build();
    }
    
}