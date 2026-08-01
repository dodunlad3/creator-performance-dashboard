package com.creatordash.video;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface VideoRepository extends JpaRepository<Video, UUID>, JpaSpecificationExecutor<Video> {

    Optional<Video> findByIdAndUserId(UUID id, UUID userId);

    Optional<Video> findByUserIdAndExternalId(UUID userId, String externalId);

    @Query("SELECT v FROM Video v WHERE v.userId = :userId "
            + "AND v.publishedAt >= :from AND v.publishedAt < :to ORDER BY v.publishedAt")
    List<Video> findAllInRange(@Param("userId") UUID userId,
                               @Param("from") Instant from,
                               @Param("to") Instant to);

    List<Video> findAllByUserIdOrderByPublishedAtDesc(UUID userId);

    void deleteAllByUserIdAndDemoTrue(UUID userId);
}
