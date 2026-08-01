package com.creatordash.follower;

import com.creatordash.follower.dto.FollowerSnapshotRequest;
import com.creatordash.follower.dto.FollowerSnapshotResponse;
import com.creatordash.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/followers")
@Tag(name = "Follower snapshots", description = "Manually recorded follower counts")
public class FollowerSnapshotController {

    private final FollowerSnapshotService snapshotService;

    public FollowerSnapshotController(FollowerSnapshotService snapshotService) {
        this.snapshotService = snapshotService;
    }

    @GetMapping
    @Operation(summary = "List all follower snapshots in date order")
    public List<FollowerSnapshotResponse> list(@AuthenticationPrincipal UserPrincipal principal) {
        return snapshotService.list(principal.getId());
    }

    @PostMapping
    @Operation(summary = "Record a follower count for a date (overwrites the same date)")
    public FollowerSnapshotResponse record(@AuthenticationPrincipal UserPrincipal principal,
                                           @Valid @RequestBody FollowerSnapshotRequest request) {
        return snapshotService.record(principal.getId(), request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a follower snapshot")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal UserPrincipal principal, @PathVariable UUID id) {
        snapshotService.delete(principal.getId(), id);
        return ResponseEntity.noContent().build();
    }
}
