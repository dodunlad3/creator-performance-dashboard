package com.creatordash.review;

import com.creatordash.common.exception.NotFoundException;
import com.creatordash.livestream.LivestreamRepository;
import com.creatordash.review.dto.StreamReviewRequest;
import com.creatordash.review.dto.StreamReviewResponse;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StreamReviewService {

    private final StreamReviewRepository reviewRepository;
    private final LivestreamRepository livestreamRepository;

    public StreamReviewService(StreamReviewRepository reviewRepository,
                               LivestreamRepository livestreamRepository) {
        this.reviewRepository = reviewRepository;
        this.livestreamRepository = livestreamRepository;
    }

    @Transactional(readOnly = true)
    public StreamReviewResponse getForLivestream(UUID userId, UUID livestreamId) {
        requireOwnedLivestream(userId, livestreamId);
        return reviewRepository.findByLivestreamId(livestreamId)
                .map(StreamReviewResponse::from)
                .orElseThrow(() -> NotFoundException.of("Review for livestream", livestreamId));
    }

    /**
     * Creates the review on first save and updates it afterwards (one review per stream).
     */
    @Transactional
    public StreamReviewResponse upsert(UUID userId, UUID livestreamId, StreamReviewRequest request) {
        requireOwnedLivestream(userId, livestreamId);
        StreamReview review = reviewRepository.findByLivestreamId(livestreamId)
                .orElseGet(() -> new StreamReview(livestreamId));
        review.setWentWell(trimOrNull(request.wentWell()));
        review.setWentPoorly(trimOrNull(request.wentPoorly()));
        review.setMemorableMoments(trimOrNull(request.memorableMoments()));
        review.setClipTimestamps(trimOrNull(request.clipTimestamps()));
        review.setTechnicalIssues(trimOrNull(request.technicalIssues()));
        review.setNextStreamIdeas(trimOrNull(request.nextStreamIdeas()));
        review.setRating(request.rating());
        return StreamReviewResponse.from(reviewRepository.save(review));
    }

    @Transactional
    public void delete(UUID userId, UUID livestreamId) {
        requireOwnedLivestream(userId, livestreamId);
        reviewRepository.findByLivestreamId(livestreamId).ifPresent(reviewRepository::delete);
    }

    private void requireOwnedLivestream(UUID userId, UUID livestreamId) {
        livestreamRepository.findByIdAndUserId(livestreamId, userId)
                .orElseThrow(() -> NotFoundException.of("Livestream", livestreamId));
    }

    private String trimOrNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
