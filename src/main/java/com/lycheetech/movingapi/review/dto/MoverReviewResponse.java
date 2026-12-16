package com.lycheetech.movingapi.review.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Data
@Builder
public class MoverReviewResponse {
    private UUID id;
    private UUID moveId;
    private UUID moverId;
    private Integer rating;
    private String comment;
    private List<ReviewTagSummary> tags;
    // First name only, to avoid exposing the full customer identity on a
    // mover's public profile.
    private String customerFirstName;
    private boolean verified;
    private LocalDateTime createdAt;

    @Data
    @Builder
    public static class ReviewTagSummary {
        private String code;
        private String label;
        private String sentiment;
    }
}
