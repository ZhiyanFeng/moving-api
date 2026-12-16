package com.lycheetech.movingapi.lookup.geo;

import com.lycheetech.movingapi.common.response.ApiResponse;
import com.lycheetech.movingapi.lookup.geo.dto.SubAreaResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/sub-areas")
@RequiredArgsConstructor
public class SubAreaController {

    private final SubAreaService subAreaService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<SubAreaResponse>>> getAll(
            @RequestParam(required = false) Long metroAreaId) {
        return ResponseEntity.ok(ApiResponse.success(subAreaService.findActive(metroAreaId)));
    }
}
