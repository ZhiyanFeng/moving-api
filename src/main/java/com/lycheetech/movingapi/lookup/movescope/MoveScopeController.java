package com.lycheetech.movingapi.lookup.movescope;

import com.lycheetech.movingapi.common.response.ApiResponse;
import com.lycheetech.movingapi.lookup.movescope.dto.MoveScopeResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/move-scopes")
@RequiredArgsConstructor
public class MoveScopeController {

    private final MoveScopeService moveScopeService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<MoveScopeResponse>>> getAll(
            @RequestParam(required = false) Long movingServiceId) {
        List<MoveScopeResponse> response = movingServiceId != null
                ? moveScopeService.findByMovingServiceId(movingServiceId)
                : moveScopeService.findAll();
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<MoveScopeResponse>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(moveScopeService.findById(id)));
    }

    @GetMapping("/slug/{slug}")
    public ResponseEntity<ApiResponse<MoveScopeResponse>> getBySlug(@PathVariable String slug) {
        return ResponseEntity.ok(ApiResponse.success(moveScopeService.findBySlug(slug)));
    }
}
