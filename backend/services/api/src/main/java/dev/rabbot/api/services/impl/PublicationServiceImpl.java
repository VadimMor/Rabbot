package dev.rabbot.api.services.impl;

import dev.rabbot.api.dto.request.ScheduleRequest;
import dev.rabbot.api.dto.response.PostResponse;
import dev.rabbot.api.dto.response.PublicationResponse;
import dev.rabbot.api.enums.ChannelStatus;
import dev.rabbot.api.model.Channel;
import dev.rabbot.api.model.Post;
import dev.rabbot.api.model.PostVariant;
import dev.rabbot.api.model.Publication;
import dev.rabbot.api.repository.ChannelRepository;
import dev.rabbot.api.repository.PublicationRepository;
import dev.rabbot.api.services.PublicationService;
import dev.rabbot.api.utils.BadRequestException;
import dev.rabbot.api.utils.ConflictException;
import dev.rabbot.api.utils.NotFoundException;
import dev.rabbot.api.utils.PublicationMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@Transactional
public class PublicationServiceImpl implements PublicationService {

    // В такие каналы публиковать нельзя: отключён пользователем или истёк токен.
    // ERROR не здесь: прошлая неудача ещё не значит, что канал сломан.
    private static final Set<ChannelStatus> NOT_PUBLISHABLE =
            EnumSet.of(ChannelStatus.DISCONNECTED, ChannelStatus.NEEDS_REAUTH);

    private final PostLoader postLoader;
    private final ChannelRepository channelRepository;
    private final PublicationRepository publicationRepository;
    private final PublicationMapper publicationMapper;

    public PublicationServiceImpl(PostLoader postLoader,
                                  ChannelRepository channelRepository,
                                  PublicationRepository publicationRepository,
                                  PublicationMapper publicationMapper) {
        this.postLoader = postLoader;
        this.channelRepository = channelRepository;
        this.publicationRepository = publicationRepository;
        this.publicationMapper = publicationMapper;
    }

    @Override
    public PostResponse schedule(UUID tenantId, UUID postId, int version, ScheduleRequest request) {
        Post post = postLoader.loadChecked(tenantId, postId, version);

        // Сначала статус: незачем проверять каналы у поста, который планировать нельзя.
        // Не APPROVED → moveTo внутри бросит 409.
        post.schedule();

        Set<UUID> seenChannels = new HashSet<>();
        for (ScheduleRequest.Item item : request.publications()) {
            if (!seenChannels.add(item.channelId())) {
                throw new BadRequestException("Канал " + item.channelId() + " указан дважды");
            }

            // Канал чужой организации не отличаем от несуществующего: 404 в обоих случаях.
            Channel channel = channelRepository.findByIdAndTenantId(item.channelId(), tenantId)
                    .orElseThrow(() -> new NotFoundException("Канал " + item.channelId() + " не найден"));

            // Канал другого бренда той же организации. Составной FK в БД это не поймает:
            // он сверяет только tenant_id. Поэтому проверяем здесь.
            // getId() у LAZY-бренда запроса не делает.
            if (!channel.getBrand().getId().equals(post.getBrand().getId())) {
                throw new ConflictException("Канал " + channel.getId() + " принадлежит другому бренду");
            }

            if (NOT_PUBLISHABLE.contains(channel.getStatus())) {
                throw new ConflictException("Канал «" + channel.getDisplayName() + "» в статусе "
                        + channel.getStatus() + ", публиковать в него нельзя");
            }

            PostVariant variant = post.publishableVariantOf(channel.getPlatform())
                    .orElseThrow(() -> new ConflictException(
                            "Нет выбранного варианта с текстом для площадки " + channel.getPlatform()));

            publicationRepository.save(new Publication(variant, channel, item.scheduledAt()));
        }

        // Любое исключение выше откатывает транзакцию целиком: ни одна публикация не сохранится,
        // и пост останется APPROVED. Запланировать «наполовину» нельзя.
        // status — поле строки post, поэтому при flush вырастет @Version. Если параллельный
        // запрос успел изменить пост, UPDATE не найдёт старую версию → 409, и публикации
        // этого запроса тоже откатятся.
        return postLoader.saveAndReload(post);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PublicationResponse> listByPost(UUID tenantId, UUID postId) {
        // Проверяем, что пост свой: иначе по чужому id вернулся бы пустой список, а не 404.
        postLoader.findWithVariantsOrThrow(tenantId, postId);
        return publicationRepository.findAllOfPost(tenantId, postId).stream()
                .map(publicationMapper::toResponse)
                .toList();
    }
}