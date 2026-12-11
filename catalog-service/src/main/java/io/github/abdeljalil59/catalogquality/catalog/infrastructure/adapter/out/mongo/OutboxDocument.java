package io.github.abdeljalil59.catalogquality.catalog.infrastructure.adapter.out.mongo;

import java.time.Instant;
import java.util.Map;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("outbox")
public record OutboxDocument(
        @Id String id,
        String type,
        int version,
        String cle,
        Instant occurredAt,
        Map<String, Object> data,
        String statut,
        int rang) {
}