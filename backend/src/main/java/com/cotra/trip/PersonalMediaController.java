package com.cotra.trip;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.cotra.auth.LoginUser;
import com.cotra.common.ApiException;
import com.cotra.common.ErrorCode;
import com.cotra.trip.dto.PersonalNoteResponse;
import com.cotra.trip.dto.PersonalPhotoResponse;

@RestController
@RequestMapping("/api/users/me")
public class PersonalMediaController {
    private final PersonalMediaService mediaService;

    public PersonalMediaController(PersonalMediaService mediaService) {
        this.mediaService = mediaService;
    }

    @GetMapping("/photos")
    public ResponseEntity<List<PersonalPhotoResponse>> listPhotos(
            @LoginUser long currentUserId,
            @RequestParam MultiValueMap<String, String> params) throws SQLException {
        return ResponseEntity.ok(mediaService.listPhotos(currentUserId, filter(params, "unclassified")));
    }

    @GetMapping("/notes")
    public ResponseEntity<List<PersonalNoteResponse>> listNotes(
            @LoginUser long currentUserId,
            @RequestParam MultiValueMap<String, String> params) throws SQLException {
        return ResponseEntity.ok(mediaService.listNotes(currentUserId, filter(params, "tripOnly")));
    }

    @GetMapping("/notes/{noteId}")
    public ResponseEntity<PersonalNoteResponse> getNote(
            @LoginUser long currentUserId,
            @PathVariable("noteId") int noteId) throws SQLException {
        return ResponseEntity.ok(mediaService.getNote(currentUserId, noteId));
    }

    private PersonalMediaFilter filter(MultiValueMap<String, String> params, String flag) {
        String rawFlag = value(params, flag);
        if (rawFlag != null && !"true".equalsIgnoreCase(rawFlag) && !"false".equalsIgnoreCase(rawFlag)) {
            throw new ApiException(ErrorCode.INVALID_INPUT, flag + " 只支持 true 或 false");
        }
        return new PersonalMediaFilter(
                id(params, "tripId"), id(params, "visitId"), id(params, "locationId"), id(params, "regionId"),
                date(params, "startDate"), date(params, "endDate"), Boolean.parseBoolean(rawFlag));
    }

    // 省略参数表示不筛选，显式空值或重复参数不能悄悄改变查询范围。
    private String value(MultiValueMap<String, String> params, String name) {
        List<String> values = params.get(name);
        if (values == null) {
            return null;
        }
        if (values.size() != 1 || values.getFirst().isBlank()) {
            throw new ApiException(ErrorCode.INVALID_INPUT, name + " 不能为空或重复提交");
        }
        return values.getFirst();
    }

    private Integer id(MultiValueMap<String, String> params, String name) {
        String raw = value(params, name);
        try {
            return raw == null ? null : Integer.valueOf(raw);
        } catch (NumberFormatException ex) {
            throw new ApiException(ErrorCode.INVALID_INPUT, name + " 必须是整数");
        }
    }

    private LocalDate date(MultiValueMap<String, String> params, String name) {
        String raw = value(params, name);
        try {
            return raw == null ? null : LocalDate.parse(raw);
        } catch (DateTimeParseException ex) {
            throw new ApiException(ErrorCode.INVALID_INPUT, name + " 请按 yyyy-MM-dd 格式提供有效日期");
        }
    }
}
