package io.github.abdeljalil59.catalogquality.quality.application.port.in;

import java.util.UUID;

public record VariantAjouteRecu(String eventId, UUID modeleId) implements EvenementCatalogue {
}