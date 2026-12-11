package io.github.abdeljalil59.catalogquality.catalog.infrastructure.adapter.out.mongo;

import java.util.List;
import java.util.Map;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("modeles")
public record ModeleDocument(
        @Id String id,
        String nom,
        String categorie,
        Map<String, String> attributs,
        String vendeur,
        List<String> axes,
        List<VariantDocument> variants) {
}