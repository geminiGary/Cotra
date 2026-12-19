package com.cotra.note;

import java.sql.SQLException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.cotra.auth.LoginUser;
import com.cotra.note.dto.TravelNoteRequest;
import com.cotra.note.dto.TravelNoteResponse;

@RestController
@RequestMapping("/api/trips/{tripId}/notes")
public class TravelNoteController {
    private final TravelNoteService travelNoteService;

    public TravelNoteController(TravelNoteService travelNoteService) {
        this.travelNoteService = travelNoteService;
    }

    @PostMapping
    public ResponseEntity<TravelNoteResponse> create(
            @LoginUser long currentUserId,
            @PathVariable("tripId") long tripId,
            @RequestBody TravelNoteRequest body) throws SQLException {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(travelNoteService.create(tripId, currentUserId, body));
    }
}
