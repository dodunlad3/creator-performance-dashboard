package com.creatordash.video;

import com.creatordash.common.PageResponse;
import com.creatordash.common.Platform;
import com.creatordash.common.exception.NotFoundException;
import com.creatordash.user.UserService;
import com.creatordash.video.dto.VideoRequest;
import com.creatordash.video.dto.VideoResponse;
import jakarta.persistence.criteria.Predicate;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VideoService {

    private static final Set<String> SORTABLE_FIELDS =
            Set.of("publishedAt", "title", "views", "likes", "createdAt");

    private final VideoRepository videoRepository;
    private final VideoMapper mapper;
    private final UserService userService;

    public VideoService(VideoRepository videoRepository, VideoMapper mapper, UserService userService) {
        this.videoRepository = videoRepository;
        this.mapper = mapper;
        this.userService = userService;
    }

    @Transactional
    public VideoResponse create(UUID userId, VideoRequest request) {
        ZoneId zone = zoneOf(userId);
        Video video = new Video(userId);
        mapper.applyRequest(video, request, zone);
        return mapper.toResponse(videoRepository.save(video), zone);
    }

    @Transactional(readOnly = true)
    public VideoResponse get(UUID userId, UUID id) {
        return mapper.toResponse(getOwned(userId, id), zoneOf(userId));
    }

    @Transactional
    public VideoResponse update(UUID userId, UUID id, VideoRequest request) {
        ZoneId zone = zoneOf(userId);
        Video video = getOwned(userId, id);
        mapper.applyRequest(video, request, zone);
        return mapper.toResponse(video, zone);
    }

    @Transactional
    public void delete(UUID userId, UUID id) {
        videoRepository.delete(getOwned(userId, id));
    }

    @Transactional(readOnly = true)
    public PageResponse<VideoResponse> search(UUID userId, String query, Platform platform,
                                              String contentCategory, String game,
                                              LocalDate dateFrom, LocalDate dateTo,
                                              int page, int size, String sort, String direction) {
        ZoneId zone = zoneOf(userId);
        Specification<Video> spec =
                buildSpecification(userId, query, platform, contentCategory, game, dateFrom, dateTo, zone);
        return PageResponse.from(
                videoRepository.findAll(spec, pageable(page, size, sort, direction)),
                video -> mapper.toResponse(video, zone));
    }

    private ZoneId zoneOf(UUID userId) {
        return userService.zoneOf(userService.getUser(userId));
    }

    private Video getOwned(UUID userId, UUID id) {
        return videoRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> NotFoundException.of("Video", id));
    }

    private Specification<Video> buildSpecification(UUID userId, String query, Platform platform,
                                                    String contentCategory, String game,
                                                    LocalDate dateFrom, LocalDate dateTo, ZoneId zone) {
        return (root, criteriaQuery, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("userId"), userId));
            if (query != null && !query.isBlank()) {
                String like = "%" + query.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), like),
                        cb.like(cb.lower(cb.coalesce(root.<String>get("caption"), "")), like)));
            }
            if (platform != null) {
                predicates.add(cb.equal(root.get("platform"), platform));
            }
            if (contentCategory != null && !contentCategory.isBlank()) {
                predicates.add(cb.equal(cb.lower(root.get("contentCategory")),
                        contentCategory.trim().toLowerCase()));
            }
            if (game != null && !game.isBlank()) {
                predicates.add(cb.equal(cb.lower(root.get("game")), game.trim().toLowerCase()));
            }
            if (dateFrom != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("publishedAt"),
                        dateFrom.atStartOfDay(zone).toInstant()));
            }
            if (dateTo != null) {
                predicates.add(cb.lessThan(root.get("publishedAt"),
                        dateTo.plusDays(1).atStartOfDay(zone).toInstant()));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private Pageable pageable(int page, int size, String sort, String direction) {
        String sortField = SORTABLE_FIELDS.contains(sort) ? sort : "publishedAt";
        Sort.Direction sortDirection = "asc".equalsIgnoreCase(direction) ? Sort.Direction.ASC : Sort.Direction.DESC;
        return PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, 100), Sort.by(sortDirection, sortField));
    }
}
