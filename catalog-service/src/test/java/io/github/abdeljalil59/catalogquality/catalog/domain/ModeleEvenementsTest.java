package io.github.abdeljalil59.catalogquality.catalog.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ModeleEvenementsTest {

    private static Modele perceuseXr() {
        return Modele.soumettre(
                "Perceuse XR",
                "Outillage",
                Map.of("marque", "Bosch"),
                "vendeur-1",
                List.of("puissance", "couleur"));
    }

    @Test
    void modeleSoumisPorteLesDonneesDontLeServiceQualiteABesoin() {
        Modele modele = perceuseXr();

        ModeleSoumis evenement = assertInstanceOf(ModeleSoumis.class, modele.evenementsProduits().get(0));

        assertEquals(modele.id(), evenement.modeleId());
        assertEquals("Perceuse XR", evenement.nom());
        assertEquals("Outillage", evenement.categorie());
        assertEquals("vendeur-1", evenement.vendeur());
        assertEquals(Map.of("marque", "Bosch"), evenement.attributs());
        assertEquals(Set.of("puissance", "couleur"), evenement.axes());
    }

    @Test
    void variantAjoutePorteLIdentifiantDuModeleEtLesValeurs() {
        Modele modele = perceuseXr();

        modele.ajouterVariant(Map.of("puissance", "18 V", "couleur", "rouge"));

        VariantAjoute evenement = assertInstanceOf(VariantAjoute.class, modele.evenementsProduits().get(1));
        assertEquals(modele.id(), evenement.modeleId());
        assertEquals(Map.of("puissance", "18 V", "couleur", "rouge"), evenement.valeursParAxe());
    }

    @Test
    void uneActionRefuseeNeProduitAucunEvenement() {
        Modele modele = perceuseXr();

        assertThrows(InvariantViole.class, () -> modele.ajouterVariant(Map.of("puissance", "18 V")));

        assertEquals(1, modele.evenementsProduits().size());
    }
}
