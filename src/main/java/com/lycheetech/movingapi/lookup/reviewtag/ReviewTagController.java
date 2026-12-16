package com.lycheetech.movingapi.lookup.reviewtag;

import com.lycheetech.movingapi.common.response.ApiResponse;
import com.lycheetech.movingapi.lookup.reviewtag.dto.ReviewTagResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Read-only catalog endpoint: the mobile app uses this to render the fixed
 * set of attribute tags a customer can pick from when leaving a review.
 */
@RestController
@RequestMapping("/api/v1/review-tags")
@RequiredArgsConstructor
public class ReviewTagController {

    private final ReviewTagService reviewTagService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<ReviewTagResponse>>> getAll() {
        return ResponseEntity.ok(ApiResponse.success(reviewTagService.findAll()));
    }
}
