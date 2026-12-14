package io.github.abdeljalil59.catalogquality.quality.application.port.in;

public sealed interface EvenementCatalogue permits ModeleSoumisRecu, VariantAjouteRecu {

    String eventId();
}