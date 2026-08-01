package com.creatordash.livestream;

import com.creatordash.common.PageResponse;
import com.creatordash.common.Platform;
import com.creatordash.common.exception.NotFoundException;
import com.creatordash.livestream.dto.LivestreamRequest;
import com.creatordash.livestream.dto.LivestreamResponse;
import jakarta.persistence.criteria.Predicate;
import java.time.LocalDate;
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
public class LivestreamService {

    private static final Set<String> SORTABLE_FIELDS =
            Set.of("streamDate", "title", "peakViewers", "averageViewers", "createdAt");

    private final LivestreamRepository livestreamRepository;
    private final LivestreamMapper mapper;

    public LivestreamService(LivestreamRepository livestreamRepository, LivestreamMapper mapper) {
        this.livestreamRepository = livestreamRepository;
        this.mapper = mapper;
    }

    @Transactional
    public LivestreamResponse create(UUID userId, LivestreamRequest request) {
        Livestream livestream = new Livestream(userId);
        mapper.applyRequest(livestream, request);
        return mapper.toResponse(livestreamRepository.save(livestream));
    }

    @Transactional(readOnly = true)
    public LivestreamResponse get(UUID userId, UUID id) {
        return mapper.toResponse(getOwned(userId, id));
    }

    @Transactional
    public LivestreamResponse update(UUID userId, UUID id, LivestreamRequest request) {
        Livestream livestream = getOwned(userId, id);
        mapper.applyRequest(livestream, request);
        return mapper.toResponse(livestream);
    }

    @Transactional
    public void delete(UUID userId, UUID id) {
        livestreamRepository.delete(getOwned(userId, id));
    }

    @Transactional(readOnly = true)
    public PageResponse<LivestreamResponse> search(UUID userId, String query, Platform platform,
                                                   String category, LocalDate dateFrom, LocalDate dateTo,
                                                   int page, int size, String sort, String direction) {
        Specification<Livestream> spec = buildSpecification(userId, query, platform, category, dateFrom, dateTo);
        return PageResponse.from(
                livestreamRepository.findAll(spec, pageable(page, size, sort, direction)),
                mapper::toResponse);
    }

    private Livestream getOwned(UUID userId, UUID id) {
        return livestreamRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> NotFoundException.of("Livestream", id));
    }

    private Specification<Livestream> buildSpecification(UUID userId, String query, Platform platform,
                                                         String category, LocalDate dateFrom, LocalDate dateTo) {
        return (root, criteriaQuery, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("userId"), userId));
            if (query != null && !query.isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("title")), "%" + query.trim().toLowerCase() + "%"));
            }
            if (platform != null) {
                predicates.add(cb.equal(root.get("platform"), platform));
            }
            if (category != null && !category.isBlank()) {
                predicates.add(cb.equal(cb.lower(root.get("category")), category.trim().toLowerCase()));
            }
            if (dateFrom != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("streamDate"), dateFrom));
            }
            if (dateTo != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("streamDate"), dateTo));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private Pageable pageable(int page, int size, String sort, String direction) {
        String sortField = SORTABLE_FIELDS.contains(sort) ? sort : "streamDate";
        Sort.Direction sortDirection = "asc".equalsIgnoreCase(direction) ? Sort.Direction.ASC : Sort.Direction.DESC;
        return PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, 100), Sort.by(sortDirection, sortField));
    }
}
