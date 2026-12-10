package io.github.abdeljalil59.catalogquality.catalog.domain;

import java.util.UUID;

public record ModeleSoumis(UUID modeleId, String nom) implements EvenementDomaine {
}