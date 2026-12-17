package io.github.abdeljalil59.catalogquality.reporting.domain;

import java.util.Map;

public record StatistiquesCatalogue(
        Map<String, Long> modelesParCategorie,
        Map<String, Long> modelesParVendeur,
        long variants) {

    public StatistiquesCatalogue {
        modelesParCategorie = Map.copyOf(Exigences.present(modelesParCategorie, "modelesParCategorie"));
        modelesParVendeur = Map.copyOf(Exigences.present(modelesParVendeur, "modelesParVendeur"));
        if (variants < 0) {
            throw new IllegalArgumentException("variants ne peut pas etre negatif");
        }
    }

    public static StatistiquesCatalogue vide() {
        return new StatistiquesCatalogue(Map.of(), Map.of(), 0);
    }
}