package dev.rabbot.api.repository;

import dev.rabbot.api.model.Publication;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface PublicationRepository extends JpaRepository<Publication, UUID> {

    // Публикации поста: публикация → вариант → пост. Свой запрос вместо имени метода,
    // чтобы сразу подгрузить канал (JOIN FETCH): в ответе нужна его площадка.
    // Без этого на каждую публикацию был бы отдельный SELECT канала (проблема N+1).
    // Порядок — по времени, как в календаре; id — чтобы порядок был стабильным при равном времени.
    @Query("""
            SELECT p FROM Publication p
            JOIN FETCH p.channel
            WHERE p.tenantId = :tenantId
              AND p.variant.post.id = :postId
            ORDER BY p.scheduledAt, p.id
            """)
    List<Publication> findAllOfPost(@Param("tenantId") UUID tenantId, @Param("postId") UUID postId);
}