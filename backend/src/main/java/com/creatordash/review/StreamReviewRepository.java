package com.creatordash.review;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StreamReviewRepository extends JpaRepository<StreamReview, UUID> {

    Optional<StreamReview> findByLivestreamId(UUID livestreamId);
}
