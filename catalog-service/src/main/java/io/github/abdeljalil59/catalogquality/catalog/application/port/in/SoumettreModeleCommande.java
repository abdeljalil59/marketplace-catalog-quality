package io.github.abdeljalil59.catalogquality.catalog.application.port.in;

import java.util.List;
import java.util.Map;

public record SoumettreModeleCommande(
        String nom,
        String categorie,
        Map<String, String> attributs,
        String vendeur,
        List<String> axes) {
}