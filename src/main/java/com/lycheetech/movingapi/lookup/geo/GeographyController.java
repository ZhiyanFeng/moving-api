package com.lycheetech.movingapi.lookup.geo;

import com.lycheetech.movingapi.common.response.ApiResponse;
import com.lycheetech.movingapi.lookup.geo.dto.GeographyCountryResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Full nested location tree (Country -> Subdivision -> MetroArea -> SubArea)
 * for the frontend's cascading area/sub-area picker.
 */
@RestController
@RequestMapping("/api/v1/geography")
@RequiredArgsConstructor
public class GeographyController {

    private final GeographyService geographyService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<GeographyCountryResponse>>> getAll() {
        return ResponseEntity.ok(ApiResponse.success(geographyService.findAll()));
    }
}
