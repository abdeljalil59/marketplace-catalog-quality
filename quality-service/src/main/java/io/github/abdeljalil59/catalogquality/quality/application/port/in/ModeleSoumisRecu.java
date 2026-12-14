package io.github.abdeljalil59.catalogquality.quality.application.port.in;

import java.util.Map;
import java.util.UUID;

public record ModeleSoumisRecu(
        String eventId, UUID modeleId, String nom, Map<String, String> attributs)
        implements EvenementCatalogue {
}