package dev.rabbot.api.services;

import dev.rabbot.api.dto.request.ScheduleRequest;
import dev.rabbot.api.dto.response.PostResponse;
import dev.rabbot.api.dto.response.PublicationResponse;

import java.util.List;
import java.util.UUID;

// Планирование публикаций поста и их просмотр.
public interface PublicationService {

    PostResponse schedule(UUID tenantId, UUID postId, int version, ScheduleRequest request);

    List<PublicationResponse> listByPost(UUID tenantId, UUID postId);
}