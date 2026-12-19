package com.cotra.note;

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
import com.cotra.note.dto.TravelNoteRequest;
import com.cotra.note.dto.TravelNoteResponse;

@RestController
@RequestMapping("/api/trips/{tripId}/notes")
public class TravelNoteController {
    private final TravelNoteService travelNoteService;

    public TravelNoteController(TravelNoteService travelNoteService) {
        this.travelNoteService = travelNoteService;
    }

    @GetMapping
    public ResponseEntity<List<TravelNoteResponse>> list(
            @LoginUser long currentUserId,
            @PathVariable("tripId") long tripId,
            @RequestParam(name = "visitId", required = false) String visitIdParam,
            @RequestParam(name = "authorId", required = false) String authorIdParam,
            @RequestParam(name = "tripOnly", defaultValue = "false") boolean tripOnly) throws SQLException {
        // 直接绑定数字会将空字符串转成 null，导致传入空编号时意外取消筛选。
        Integer visitId;
        Long authorId;
        try {
            visitId = visitIdParam == null ? null : Integer.valueOf(visitIdParam);
            authorId = authorIdParam == null ? null : Long.valueOf(authorIdParam);
        } catch (NumberFormatException ex) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "到访编号和作者编号必须是整数");
        }
        return ResponseEntity.ok(travelNoteService.list(tripId, currentUserId, visitId, authorId, tripOnly));
    }

    @PostMapping
    public ResponseEntity<TravelNoteResponse> create(
            @LoginUser long currentUserId,
            @PathVariable("tripId") long tripId,
            @RequestBody TravelNoteRequest body) throws SQLException {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(travelNoteService.create(tripId, currentUserId, body));
    }

    @PutMapping("/{noteId}")
    public ResponseEntity<TravelNoteResponse> update(
            @LoginUser long currentUserId,
            @PathVariable("tripId") long tripId,
            @PathVariable("noteId") int noteId,
            @RequestBody TravelNoteRequest body) throws SQLException {
        return ResponseEntity.ok(travelNoteService.update(tripId, noteId, currentUserId, body));
    }

    @DeleteMapping("/{noteId}")
    public ResponseEntity<Void> delete(
            @LoginUser long currentUserId,
            @PathVariable("tripId") long tripId,
            @PathVariable("noteId") int noteId) throws SQLException {
        travelNoteService.delete(tripId, noteId, currentUserId);
        return ResponseEntity.noContent().build();
    }
}
