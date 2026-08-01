package com.creatordash.idea;

import com.creatordash.idea.dto.ContentIdeaRequest;
import com.creatordash.idea.dto.ContentIdeaResponse;
import com.creatordash.idea.dto.UpdateIdeaStatusRequest;
import com.creatordash.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/ideas")
@Tag(name = "Content ideas", description = "Plan future content on a status board")
public class ContentIdeaController {

    private final ContentIdeaService ideaService;

    public ContentIdeaController(ContentIdeaService ideaService) {
        this.ideaService = ideaService;
    }

    @GetMapping
    @Operation(summary = "List all content ideas")
    public List<ContentIdeaResponse> list(@AuthenticationPrincipal UserPrincipal principal) {
        return ideaService.list(principal.getId());
    }

    @PostMapping
    @Operation(summary = "Add a content idea")
    public ResponseEntity<ContentIdeaResponse> create(@AuthenticationPrincipal UserPrincipal principal,
                                                      @Valid @RequestBody ContentIdeaRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ideaService.create(principal.getId(), request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a content idea")
    public ContentIdeaResponse update(@AuthenticationPrincipal UserPrincipal principal, @PathVariable UUID id,
                                      @Valid @RequestBody ContentIdeaRequest request) {
        return ideaService.update(principal.getId(), id, request);
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Change only the status of an idea (kanban drag)")
    public ContentIdeaResponse updateStatus(@AuthenticationPrincipal UserPrincipal principal, @PathVariable UUID id,
                                            @Valid @RequestBody UpdateIdeaStatusRequest request) {
        return ideaService.updateStatus(principal.getId(), id, request.status());
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a content idea")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal UserPrincipal principal, @PathVariable UUID id) {
        ideaService.delete(principal.getId(), id);
        return ResponseEntity.noContent().build();
    }
}
