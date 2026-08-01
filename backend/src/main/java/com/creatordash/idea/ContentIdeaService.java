package com.creatordash.idea;

import com.creatordash.common.exception.NotFoundException;
import com.creatordash.idea.dto.ContentIdeaRequest;
import com.creatordash.idea.dto.ContentIdeaResponse;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ContentIdeaService {

    private final ContentIdeaRepository ideaRepository;

    public ContentIdeaService(ContentIdeaRepository ideaRepository) {
        this.ideaRepository = ideaRepository;
    }

    @Transactional(readOnly = true)
    public List<ContentIdeaResponse> list(UUID userId) {
        return ideaRepository.findAllByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(ContentIdeaResponse::from)
                .toList();
    }

    @Transactional
    public ContentIdeaResponse create(UUID userId, ContentIdeaRequest request) {
        ContentIdea idea = new ContentIdea(userId);
        apply(idea, request);
        return ContentIdeaResponse.from(ideaRepository.save(idea));
    }

    @Transactional
    public ContentIdeaResponse update(UUID userId, UUID id, ContentIdeaRequest request) {
        ContentIdea idea = getOwned(userId, id);
        apply(idea, request);
        return ContentIdeaResponse.from(idea);
    }

    @Transactional
    public ContentIdeaResponse updateStatus(UUID userId, UUID id, IdeaStatus status) {
        ContentIdea idea = getOwned(userId, id);
        idea.setStatus(status);
        return ContentIdeaResponse.from(idea);
    }

    @Transactional
    public void delete(UUID userId, UUID id) {
        ideaRepository.delete(getOwned(userId, id));
    }

    private ContentIdea getOwned(UUID userId, UUID id) {
        return ideaRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> NotFoundException.of("Content idea", id));
    }

    private void apply(ContentIdea idea, ContentIdeaRequest request) {
        idea.setTitle(request.title().trim());
        idea.setStatus(request.status());
        idea.setCategory(request.category() == null || request.category().isBlank()
                ? null : request.category().trim());
        idea.setTargetPlatform(request.targetPlatform());
        idea.setPriority(request.priority());
        idea.setPlannedPublishDate(request.plannedPublishDate());
        idea.setNotes(request.notes() == null || request.notes().isBlank()
                ? null : request.notes().trim());
    }
}
