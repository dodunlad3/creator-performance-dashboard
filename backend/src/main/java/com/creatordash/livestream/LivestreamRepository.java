package com.creatordash.livestream;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LivestreamRepository extends JpaRepository<Livestream, UUID>, JpaSpecificationExecutor<Livestream> {

    Optional<Livestream> findByIdAndUserId(UUID id, UUID userId);

    @Query("SELECT l FROM Livestream l WHERE l.userId = :userId "
            + "AND l.streamDate >= :from AND l.streamDate <= :to ORDER BY l.streamDate")
    List<Livestream> findAllInRange(@Param("userId") UUID userId,
                                    @Param("from") LocalDate from,
                                    @Param("to") LocalDate to);

    List<Livestream> findAllByUserIdOrderByStreamDateDesc(UUID userId);

    void deleteAllByUserIdAndDemoTrue(UUID userId);
}
