package io.github.abdeljalil59.catalogquality.catalog.infrastructure.adapter.in.rest;

import java.util.List;
import java.util.Map;

public record SoumettreModeleRequete(
        String nom,
        String categorie,
        Map<String, String> attributs,
        String vendeur,
        List<String> axes) {
}