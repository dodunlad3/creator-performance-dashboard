package com.creatordash.idea;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ContentIdeaRepository extends JpaRepository<ContentIdea, UUID> {

    Optional<ContentIdea> findByIdAndUserId(UUID id, UUID userId);

    List<ContentIdea> findAllByUserIdOrderByCreatedAtDesc(UUID userId);

    void deleteAllByUserIdAndDemoTrue(UUID userId);
}
