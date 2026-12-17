package io.github.abdeljalil59.catalogquality.reporting.domain;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StatistiquesCatalogueTest {

    @Test
    void auDebutToutEstVide() {
        StatistiquesCatalogue vide = StatistiquesCatalogue.vide();

        assertTrue(vide.modelesParCategorie().isEmpty());
        assertTrue(vide.modelesParVendeur().isEmpty());
        assertEquals(0, vide.variants());
    }

    @Test
    void conserveLesComptes() {
        StatistiquesCatalogue statistiques = new StatistiquesCatalogue(
                Map.of("outillage", 2L), Map.of("darty", 1L, "leroy", 1L), 3);

        assertEquals(2L, statistiques.modelesParCategorie().get("outillage"));
        assertEquals(1L, statistiques.modelesParVendeur().get("leroy"));
        assertEquals(3, statistiques.variants());
    }

    @Test
    void neSuitPasUneMapModifieeApresCoup() {
        Map<String, Long> categories = new HashMap<>();
        categories.put("outillage", 1L);

        StatistiquesCatalogue statistiques = new StatistiquesCatalogue(categories, Map.of(), 0);
        categories.put("jardin", 5L);

        assertEquals(Map.of("outillage", 1L), statistiques.modelesParCategorie());
    }

    @Test
    void lesMapsExposeesSontNonModifiables() {
        StatistiquesCatalogue statistiques = new StatistiquesCatalogue(Map.of("outillage", 1L), Map.of(), 0);

        assertThrows(UnsupportedOperationException.class,
                () -> statistiques.modelesParCategorie().put("jardin", 1L));
    }

    @Test
    void refuseUnNombreDeVariantsNegatif() {
        assertThrows(IllegalArgumentException.class,
                () -> new StatistiquesCatalogue(Map.of(), Map.of(), -1));
    }
}