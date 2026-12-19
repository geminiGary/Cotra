package com.cotra.trip;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.cotra.auth.LoginUser;
import com.cotra.common.ApiException;
import com.cotra.common.ErrorCode;
import com.cotra.trip.dto.VisitTimelineResponse;

@RestController
@RequestMapping("/api/users/me/visits")
public class VisitTimelineController {
    private final TripVisitService tripVisitService;

    public VisitTimelineController(TripVisitService tripVisitService) {
        this.tripVisitService = tripVisitService;
    }

    @GetMapping
    public ResponseEntity<List<VisitTimelineResponse>> list(
            @LoginUser long currentUserId,
            @RequestParam(name = "startDate", required = false) String startDate,
            @RequestParam(name = "endDate", required = false) String endDate,
            @RequestParam(name = "regionId", required = false) String regionId) throws SQLException {
        // 只在参数缺省时取消筛选，显式传入空字符串应返回 400。
        return ResponseEntity.ok(tripVisitService.listTimeline(currentUserId,
                parseDate(startDate), parseDate(endDate), parseRegionId(regionId)));
    }

    private LocalDate parseDate(String value) {
        try {
            return value == null ? null : LocalDate.parse(value);
        } catch (DateTimeParseException ex) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "请按 yyyy-MM-dd 格式提供有效日期");
        }
    }

    private Integer parseRegionId(String value) {
        try {
            return value == null ? null : Integer.valueOf(value);
        } catch (NumberFormatException ex) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "地区编号必须是整数");
        }
    }
}
