package io.github.abdeljalil59.catalogquality.notification.application.port.in;

public sealed interface EvenementCatalogue permits ModeleSoumisRecu, VariantAjouteRecu {

    String evenementId();

    String modeleId();

    String corps();
}