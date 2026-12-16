package com.lycheetech.movingapi.review;

import com.lycheetech.movingapi.auth.firebase.FirebaseUserPrincipal;
import com.lycheetech.movingapi.common.response.ApiResponse;
import com.lycheetech.movingapi.review.dto.MoverReviewRequest;
import com.lycheetech.movingapi.review.dto.MoverReviewResponse;
import com.lycheetech.movingapi.review.dto.RatingSummaryResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class MoverReviewController {

    private final MoverReviewService moverReviewService;

    @PostMapping("/api/v1/moves/{moveId}/review")
    public ResponseEntity<ApiResponse<MoverReviewResponse>> create(
            @AuthenticationPrincipal FirebaseUserPrincipal principal,
            @PathVariable UUID moveId,
            @Valid @RequestBody MoverReviewRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Review submitted",
                        moverReviewService.create(moveId, principal.getUid(), request)));
    }

    @GetMapping("/api/v1/movers/{moverId}/reviews")
    public ResponseEntity<ApiResponse<Page<MoverReviewResponse>>> getByMover(
            @PathVariable UUID moverId,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(moverReviewService.findByMover(moverId, pageable)));
    }

    @GetMapping("/api/v1/movers/{moverId}/rating-summary")
    public ResponseEntity<ApiResponse<RatingSummaryResponse>> getRatingSummary(@PathVariable UUID moverId) {
        return ResponseEntity.ok(ApiResponse.success(moverReviewService.getRatingSummary(moverId)));
    }
}
