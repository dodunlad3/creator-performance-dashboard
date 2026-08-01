package com.creatordash.video;

import com.creatordash.common.PageResponse;
import com.creatordash.common.Platform;
import com.creatordash.security.UserPrincipal;
import com.creatordash.video.dto.VideoRequest;
import com.creatordash.video.dto.VideoResponse;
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
@RequestMapping("/api/v1/videos")
@Tag(name = "Videos", description = "Track videos and clips")
public class VideoController {

    private final VideoService videoService;

    public VideoController(VideoService videoService) {
        this.videoService = videoService;
    }

    @GetMapping
    @Operation(summary = "Search, sort and filter videos with pagination")
    public PageResponse<VideoResponse> search(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Platform platform,
            @RequestParam(required = false) String contentCategory,
            @RequestParam(required = false) String game,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "publishedAt") String sort,
            @RequestParam(defaultValue = "desc") String direction) {
        return videoService.search(principal.getId(), q, platform, contentCategory, game,
                dateFrom, dateTo, page, size, sort, direction);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a video by id")
    public VideoResponse get(@AuthenticationPrincipal UserPrincipal principal, @PathVariable UUID id) {
        return videoService.get(principal.getId(), id);
    }

    @PostMapping
    @Operation(summary = "Add a video")
    public ResponseEntity<VideoResponse> create(@AuthenticationPrincipal UserPrincipal principal,
                                                @Valid @RequestBody VideoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(videoService.create(principal.getId(), request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a video")
    public VideoResponse update(@AuthenticationPrincipal UserPrincipal principal, @PathVariable UUID id,
                                @Valid @RequestBody VideoRequest request) {
        return videoService.update(principal.getId(), id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a video")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal UserPrincipal principal, @PathVariable UUID id) {
        videoService.delete(principal.getId(), id);
        return ResponseEntity.noContent().build();
    }
}
