package io.github.abdeljalil59.catalogquality.catalog.application.query;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public record ModeleDetail(
        UUID id,
        String nom,
        String categorie,
        String vendeur,
        Map<String, String> attributs,
        List<String> axes,
        List<Map<String, String>> variants) {
}