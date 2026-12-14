package io.github.abdeljalil59.catalogquality.catalog.infrastructure.adapter.out.mongo;

import java.util.List;
import java.util.Map;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("modeles_lecture")
public record ModeleLectureDocument(
        @Id String id,
        String nom,
        String categorie,
        String vendeur,
        Map<String, String> attributs,
        List<String> axes,
        List<Map<String, String>> variants,
        int nombreDeVariants) {
}