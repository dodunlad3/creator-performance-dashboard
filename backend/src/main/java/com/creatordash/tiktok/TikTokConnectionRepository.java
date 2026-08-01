package com.creatordash.tiktok;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TikTokConnectionRepository extends JpaRepository<TikTokConnection, UUID> {

    Optional<TikTokConnection> findByUserId(UUID userId);

    void deleteByUserId(UUID userId);
}
