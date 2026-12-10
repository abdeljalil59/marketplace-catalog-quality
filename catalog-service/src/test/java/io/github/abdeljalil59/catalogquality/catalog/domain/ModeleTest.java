package io.github.abdeljalil59.catalogquality.catalog.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ModeleTest {

    private static Modele perceuseXr() {
        return Modele.soumettre(
                "Perceuse XR",
                "Outillage",
                Map.of("marque", "Bosch"),
                "vendeur-1",
                List.of("puissance", "couleur"));
    }

    @Test
    void soumettreUnModeleValideProduitModeleSoumis() {
        Modele modele = perceuseXr();

        assertEquals("Perceuse XR", modele.nom());
        assertEquals(1, modele.evenementsProduits().size());
        assertInstanceOf(ModeleSoumis.class, modele.evenementsProduits().get(0));
    }

    @Test
    void soumettreUnModeleSansNomEstRefuse() {
        assertThrows(InvariantViole.class, () ->
                Modele.soumettre("", "Outillage", Map.of(), "vendeur-1", List.of("puissance")));
    }

    @Test
    void ajouterUnVariantValideProduitVariantAjoute() {
        Modele modele = perceuseXr();

        modele.ajouterVariant(Map.of("puissance", "18 V", "couleur", "rouge"));

        assertEquals(1, modele.variants().size());
        assertInstanceOf(VariantAjoute.class, modele.evenementsProduits().get(1));
    }

    @Test
    void ajouterUnVariantIncompletEstRefuse() {
        Modele modele = perceuseXr();

        assertThrows(InvariantViole.class, () ->
                modele.ajouterVariant(Map.of("puissance", "18 V")));
        assertEquals(0, modele.variants().size());
    }

    @Test
    void ajouterUnVariantDejaExistantEstRefuse() {
        Modele modele = perceuseXr();
        modele.ajouterVariant(Map.of("puissance", "18 V", "couleur", "rouge"));

        assertThrows(InvariantViole.class, () ->
                modele.ajouterVariant(Map.of("puissance", "18 V", "couleur", "rouge")));
        assertEquals(1, modele.variants().size());
    }
}