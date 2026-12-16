package com.lycheetech.movingapi.review;

import com.lycheetech.movingapi.common.audit.BaseEntity;
import com.lycheetech.movingapi.lookup.reviewtag.ReviewTag;
import com.lycheetech.movingapi.move.Move;
import com.lycheetech.movingapi.mover.Mover;
import com.lycheetech.movingapi.user.User;
import jakarta.persistence.*;
import lombok.*;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * A customer's rating/tags/comment for a single completed {@link Move}.
 * The unique, non-null FK to {@code move} is what makes a review
 * "verified" (it can only be created against a real booked move the
 * customer completed) and caps a customer at one review per move — see
 * {@code MoverReviewService.create}.
 */
@Entity
@Table(name = "mover_reviews")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MoverReview extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "move_id", nullable = false, unique = true)
    private Move move;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "mover_id", nullable = false)
    private Mover mover;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private User customer;

    // SMALLINT in the DB (ratings only ever need 1-5); Hibernate maps that
    // to Short, not Integer, for schema-validation to pass.
    @Column(nullable = false)
    private Short rating;

    @Column(columnDefinition = "TEXT")
    private String comment;

    @Column(name = "is_verified", nullable = false)
    @Builder.Default
    private boolean isVerified = true;

    // Soft-moderation flag: lets a review be hidden (e.g. flagged content)
    // without deleting it or breaking the one-review-per-move uniqueness.
    @Column(name = "is_visible", nullable = false)
    @Builder.Default
    private boolean isVisible = true;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "mover_review_tags",
            joinColumns = @JoinColumn(name = "review_id"),
            inverseJoinColumns = @JoinColumn(name = "tag_id")
    )
    @Builder.Default
    private Set<ReviewTag> tags = new HashSet<>();
}
