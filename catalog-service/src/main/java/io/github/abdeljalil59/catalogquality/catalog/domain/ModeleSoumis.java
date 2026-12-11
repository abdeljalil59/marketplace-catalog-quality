package io.github.abdeljalil59.catalogquality.catalog.domain;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

public record ModeleSoumis(
        UUID modeleId,
        String nom,
        String categorie,
        String vendeur,
        Map<String, String> attributs,
        Set<String> axes) implements EvenementDomaine {
}