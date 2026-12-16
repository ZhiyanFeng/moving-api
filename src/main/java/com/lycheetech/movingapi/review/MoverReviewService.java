package com.lycheetech.movingapi.review;

import com.lycheetech.movingapi.common.exception.BadRequestException;
import com.lycheetech.movingapi.common.exception.ResourceNotFoundException;
import com.lycheetech.movingapi.lookup.reviewtag.ReviewTag;
import com.lycheetech.movingapi.lookup.reviewtag.ReviewTagRepository;
import com.lycheetech.movingapi.move.Move;
import com.lycheetech.movingapi.move.MoveRepository;
import com.lycheetech.movingapi.mover.Mover;
import com.lycheetech.movingapi.mover.MoverRepository;
import com.lycheetech.movingapi.review.dto.MoverReviewRequest;
import com.lycheetech.movingapi.review.dto.MoverReviewResponse;
import com.lycheetech.movingapi.review.dto.RatingSummaryResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MoverReviewService {

    private static final String COMPLETED_STATUS = "COMPLETED";
    private static final int TOP_TAGS_LIMIT = 5;

    private final MoverReviewRepository moverReviewRepository;
    private final MoveRepository moveRepository;
    private final MoverRepository moverRepository;
    private final ReviewTagRepository reviewTagRepository;

    @Transactional
    public MoverReviewResponse create(UUID moveId, String firebaseUid, MoverReviewRequest request) {
        Move move = moveRepository.findById(moveId)
                .orElseThrow(() -> new ResourceNotFoundException("Move not found: " + moveId));

        // Verified = the reviewer must be the customer on this exact move,
        // and the move must actually be completed.
        if (!firebaseUid.equals(move.getCustomer().getFirebaseUid())) {
            throw new AccessDeniedException("Only the customer on this move can leave a review");
        }
        if (!COMPLETED_STATUS.equals(move.getStatus().getName())) {
            throw new BadRequestException("Move must be completed before it can be reviewed");
        }
        // The unique FK on mover_reviews.move_id enforces this too, but
        // checking here lets us return a clean 400 instead of a DB
        // constraint-violation 500.
        if (moverReviewRepository.existsByMoveId(moveId)) {
            throw new BadRequestException("This move has already been reviewed");
        }

        Set<ReviewTag> tags = resolveTags(request.getTagCodes());

        MoverReview review = MoverReview.builder()
                .move(move)
                .mover(move.getMover())
                .customer(move.getCustomer())
                .rating(request.getRating().shortValue())
                .comment(request.getComment())
                .tags(tags)
                .build();

        MoverReview saved = moverReviewRepository.save(review);
        recomputeMoverRatingAggregate(move.getMover().getId());
        return toResponse(saved);
    }

    public Page<MoverReviewResponse> findByMover(UUID moverId, Pageable pageable) {
        return moverReviewRepository.findByMoverIdAndIsVisibleTrueOrderByCreatedAtDesc(moverId, pageable)
                .map(this::toResponse);
    }

    public RatingSummaryResponse getRatingSummary(UUID moverId) {
        if (!moverRepository.existsById(moverId)) {
            throw new ResourceNotFoundException("Mover not found: " + moverId);
        }

        BigDecimal average = moverReviewRepository.findAverageRatingByMoverId(moverId);
        long count = moverReviewRepository.countByMoverIdAndIsVisibleTrue(moverId);

        Map<Integer, Long> histogram = new LinkedHashMap<>();
        for (int star = 1; star <= 5; star++) {
            histogram.put(star, 0L);
        }
        for (Object[] row : moverReviewRepository.countByRatingForMover(moverId)) {
            histogram.put(((Number) row[0]).intValue(), (Long) row[1]);
        }

        List<RatingSummaryResponse.TagCount> topTags = moverReviewRepository
                .findTopTagsForMover(moverId, PageRequest.of(0, TOP_TAGS_LIMIT))
                .stream()
                .map(row -> RatingSummaryResponse.TagCount.builder()
                        .code((String) row[0])
                        .label((String) row[1])
                        .count((Long) row[2])
                        .build())
                .toList();

        return RatingSummaryResponse.builder()
                .moverId(moverId)
                .averageRating(average != null ? average.setScale(2, RoundingMode.HALF_UP) : null)
                .reviewCount(count)
                .ratingHistogram(histogram)
                .topTags(topTags)
                .build();
    }

    // Keeps movers.average_rating/review_count in sync so mover search/sort
    // never has to aggregate mover_reviews on every read.
    private void recomputeMoverRatingAggregate(UUID moverId) {
        Mover mover = moverRepository.findById(moverId)
                .orElseThrow(() -> new ResourceNotFoundException("Mover not found: " + moverId));
        BigDecimal average = moverReviewRepository.findAverageRatingByMoverId(moverId);
        long count = moverReviewRepository.countByMoverIdAndIsVisibleTrue(moverId);
        mover.setAverageRating(average != null ? average.setScale(2, RoundingMode.HALF_UP) : null);
        mover.setReviewCount((int) count);
        moverRepository.save(mover);
    }

    private Set<ReviewTag> resolveTags(List<String> codes) {
        if (codes == null || codes.isEmpty()) {
            return new HashSet<>();
        }
        return new HashSet<>(reviewTagRepository.findAllByCodeIn(codes));
    }

    private MoverReviewResponse toResponse(MoverReview review) {
        return MoverReviewResponse.builder()
                .id(review.getId())
                .moveId(review.getMove().getId())
                .moverId(review.getMover().getId())
                .rating(review.getRating().intValue())
                .comment(review.getComment())
                .tags(review.getTags().stream()
                        .map(tag -> MoverReviewResponse.ReviewTagSummary.builder()
                                .code(tag.getCode())
                                .label(tag.getLabel())
                                .sentiment(tag.getSentiment().name())
                                .build())
                        .toList())
                .customerFirstName(review.getCustomer().getFirstName())
                .verified(review.isVerified())
                .createdAt(review.getCreatedAt())
                .build();
    }
}
