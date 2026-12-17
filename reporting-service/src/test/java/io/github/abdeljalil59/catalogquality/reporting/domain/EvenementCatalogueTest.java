package io.github.abdeljalil59.catalogquality.reporting.domain;

import io.github.abdeljalil59.catalogquality.reporting.domain.EvenementCatalogue.ModeleSoumis;
import io.github.abdeljalil59.catalogquality.reporting.domain.EvenementCatalogue.VariantAjoute;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class EvenementCatalogueTest {

    private static final UUID MODELE = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final Instant QUAND = Instant.parse("2026-12-17T09:00:00Z");

    @Test
    void unModeleSoumisConserveSesInformations() {
        ModeleSoumis evenement = new ModeleSoumis("evt-1", MODELE, QUAND, "Visseuse HD", "outillage", "darty");

        assertEquals("evt-1", evenement.evenementId());
        assertEquals(MODELE, evenement.modeleId());
        assertEquals(QUAND, evenement.survenuLe());
        assertEquals("outillage", evenement.categorie());
        assertEquals("darty", evenement.vendeur());
    }

    @Test
    void unModeleSoumisExigeUnIdentifiantDEvenement() {
        assertThrows(IllegalArgumentException.class,
                () -> new ModeleSoumis(" ", MODELE, QUAND, "Visseuse HD", "outillage", "darty"));
    }

    @Test
    void unModeleSoumisExigeUnModeleEtUneDate() {
        assertThrows(IllegalArgumentException.class,
                () -> new ModeleSoumis("evt-1", null, QUAND, "Visseuse HD", "outillage", "darty"));
        assertThrows(IllegalArgumentException.class,
                () -> new ModeleSoumis("evt-1", MODELE, null, "Visseuse HD", "outillage", "darty"));
    }

    @Test
    void unModeleSoumisExigeNomCategorieEtVendeur() {
        assertThrows(IllegalArgumentException.class,
                () -> new ModeleSoumis("evt-1", MODELE, QUAND, "", "outillage", "darty"));
        assertThrows(IllegalArgumentException.class,
                () -> new ModeleSoumis("evt-1", MODELE, QUAND, "Visseuse HD", null, "darty"));
        assertThrows(IllegalArgumentException.class,
                () -> new ModeleSoumis("evt-1", MODELE, QUAND, "Visseuse HD", "outillage", " "));
    }

    @Test
    void unVariantAjouteConserveSesInformations() {
        VariantAjoute evenement = new VariantAjoute("evt-2", MODELE, QUAND);

        assertEquals("evt-2", evenement.evenementId());
        assertEquals(MODELE, evenement.modeleId());
        assertEquals(QUAND, evenement.survenuLe());
    }

    @Test
    void unVariantAjouteExigeSesTroisInformations() {
        assertThrows(IllegalArgumentException.class, () -> new VariantAjoute("", MODELE, QUAND));
        assertThrows(IllegalArgumentException.class, () -> new VariantAjoute("evt-2", null, QUAND));
        assertThrows(IllegalArgumentException.class, () -> new VariantAjoute("evt-2", MODELE, null));
    }
}