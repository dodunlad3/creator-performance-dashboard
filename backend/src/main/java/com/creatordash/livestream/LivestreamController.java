package com.creatordash.livestream;

import com.creatordash.common.PageResponse;
import com.creatordash.common.Platform;
import com.creatordash.livestream.dto.LivestreamRequest;
import com.creatordash.livestream.dto.LivestreamResponse;
import com.creatordash.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/livestreams")
@Tag(name = "Livestreams", description = "Track livestream sessions")
public class LivestreamController {

    private final LivestreamService livestreamService;

    public LivestreamController(LivestreamService livestreamService) {
        this.livestreamService = livestreamService;
    }

    @GetMapping
    @Operation(summary = "Search and filter livestreams with pagination")
    public PageResponse<LivestreamResponse> search(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Platform platform,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "streamDate") String sort,
            @RequestParam(defaultValue = "desc") String direction) {
        return livestreamService.search(principal.getId(), q, platform, category, dateFrom, dateTo,
                page, size, sort, direction);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a livestream by id")
    public LivestreamResponse get(@AuthenticationPrincipal UserPrincipal principal, @PathVariable UUID id) {
        return livestreamService.get(principal.getId(), id);
    }

    @PostMapping
    @Operation(summary = "Add a livestream")
    public ResponseEntity<LivestreamResponse> create(@AuthenticationPrincipal UserPrincipal principal,
                                                     @Valid @RequestBody LivestreamRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(livestreamService.create(principal.getId(), request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a livestream")
    public LivestreamResponse update(@AuthenticationPrincipal UserPrincipal principal, @PathVariable UUID id,
                                     @Valid @RequestBody LivestreamRequest request) {
        return livestreamService.update(principal.getId(), id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a livestream")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal UserPrincipal principal, @PathVariable UUID id) {
        livestreamService.delete(principal.getId(), id);
        return ResponseEntity.noContent().build();
    }
}
