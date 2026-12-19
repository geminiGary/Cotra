package com.cotra.region;

import java.sql.SQLException;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.cotra.auth.LoginUser;
import com.cotra.region.dto.RegionResponse;

@RestController
@RequestMapping("/api/regions")
public class RegionController {
    private final RegionService regionService;

    public RegionController(RegionService regionService) {
        this.regionService = regionService;
    }

    @GetMapping
    public ResponseEntity<List<RegionResponse>> listRegions(
            @LoginUser long currentUserId,
            @RequestParam(name = "parentId", required = false) Integer parentId) throws SQLException {
        return ResponseEntity.ok(regionService.listRegions(parentId));
    }
}
