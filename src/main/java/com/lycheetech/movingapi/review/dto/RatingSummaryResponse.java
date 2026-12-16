package com.lycheetech.movingapi.review.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Aggregate view for a mover's public profile: average rating, a count per
 * star (1-5) for the histogram bar chart, and the most frequently selected
 * attribute tags across that mover's visible reviews.
 */
@Data
@Builder
public class RatingSummaryResponse {
    private UUID moverId;
    private BigDecimal averageRating;
    private long reviewCount;
    private Map<Integer, Long> ratingHistogram;
    private List<TagCount> topTags;

    @Data
    @Builder
    public static class TagCount {
        private String code;
        private String label;
        private long count;
    }
}
