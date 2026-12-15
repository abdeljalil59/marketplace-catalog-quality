package io.github.abdeljalil59.catalogquality.notification.application.port.in;

public record ModeleSoumisRecu(String evenementId, String modeleId, String vendeur, String corps)
        implements EvenementCatalogue {
}