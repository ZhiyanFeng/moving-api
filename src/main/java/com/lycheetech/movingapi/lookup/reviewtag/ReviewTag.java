package com.lycheetech.movingapi.lookup.reviewtag;

import jakarta.persistence.*;
import lombok.*;

/**
 * Fixed catalog of attribute tags a customer can attach to a {@code
 * MoverReview} (e.g. "On Time", "Damaged Item"). Seeded in
 * V3__add_mover_reviews.sql; kept as a closed set (not free text) so
 * filtering/analytics stay consistent, mirroring the moving_services /
 * property_types lookup tables. No timestamp columns: like bid_statuses /
 * rfq_statuses, this is static system-managed data, not mutated by users.
 */
@Entity
@Table(name = "review_tags")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReviewTag {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String code;

    @Column(nullable = false)
    private String label;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ReviewTagSentiment sentiment;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private boolean isActive = true;
}
