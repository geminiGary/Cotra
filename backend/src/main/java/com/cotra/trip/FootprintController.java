package com.cotra.trip;

import java.sql.SQLException;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.cotra.auth.LoginUser;
import com.cotra.trip.dto.ProvinceFootprintResponse;
import com.cotra.trip.dto.TravelStatisticsResponse;

@RestController
@RequestMapping("/api/users/me")
public class FootprintController {
    private final FootprintService footprintService;

    public FootprintController(FootprintService footprintService) {
        this.footprintService = footprintService;
    }

    @GetMapping("/footprints")
    public ResponseEntity<List<ProvinceFootprintResponse>> listFootprints(
            @LoginUser long currentUserId) throws SQLException {
        return ResponseEntity.ok(footprintService.listFootprints(currentUserId));
    }

    @GetMapping("/statistics")
    public ResponseEntity<TravelStatisticsResponse> getStatistics(
            @LoginUser long currentUserId) throws SQLException {
        return ResponseEntity.ok(footprintService.getStatistics(currentUserId));
    }
}
