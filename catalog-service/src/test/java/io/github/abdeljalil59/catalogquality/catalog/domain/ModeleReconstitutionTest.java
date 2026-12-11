package io.github.abdeljalil59.catalogquality.catalog.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ModeleReconstitutionTest {

    private static final Variant ROUGE = new Variant(Map.of("puissance", "18 V", "couleur", "rouge"));

    private static Modele perceuseReconstituee(UUID id) {
        return Modele.reconstituer(
                id,
                "Perceuse XR",
                "Outillage",
                Map.of("marque", "Bosch"),
                "vendeur-1",
                List.of("puissance", "couleur"),
                List.of(ROUGE));
    }

    @Test
    void reconstituerRendLesDonneesSansProduireDEvenement() {
        UUID id = UUID.randomUUID();

        Modele modele = perceuseReconstituee(id);

        assertEquals(id, modele.id());
        assertEquals("Perceuse XR", modele.nom());
        assertEquals("Outillage", modele.categorie());
        assertEquals(Map.of("marque", "Bosch"), modele.attributs());
        assertEquals("vendeur-1", modele.vendeur());
        assertEquals(Set.of("puissance", "couleur"), modele.axes());
        assertEquals(List.of(ROUGE), modele.variants());
        assertTrue(modele.evenementsProduits().isEmpty());
    }

    @Test
    void unModeleReconstituteContinueDeProtegerSesRegles() {
        Modele modele = perceuseReconstituee(UUID.randomUUID());

        assertThrows(InvariantViole.class, () ->
                modele.ajouterVariant(Map.of("puissance", "18 V", "couleur", "rouge")));
    }
}