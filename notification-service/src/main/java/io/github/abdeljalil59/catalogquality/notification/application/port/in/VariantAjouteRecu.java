package io.github.abdeljalil59.catalogquality.notification.application.port.in;

public record VariantAjouteRecu(String evenementId, String modeleId, String corps)
        implements EvenementCatalogue {
}