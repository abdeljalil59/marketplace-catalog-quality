package io.github.abdeljalil59.catalogquality.reporting.application;

import io.github.abdeljalil59.catalogquality.reporting.domain.EvenementCatalogue.ModeleSoumis;
import io.github.abdeljalil59.catalogquality.reporting.domain.EvenementCatalogue.VariantAjoute;
import io.github.abdeljalil59.catalogquality.reporting.domain.StatistiquesCatalogue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ConsulterStatistiquesHandlerTest {

    private static final Instant QUAND = Instant.parse("2026-12-17T09:00:00Z");

    private EntrepotHistoriqueEnMemoire historique;
    private EnregistrerEvenementCatalogueHandler enregistrement;
    private ConsulterStatistiquesHandler consultation;

    @BeforeEach
    void preparer() {
        historique = new EntrepotHistoriqueEnMemoire();
        enregistrement = new EnregistrerEvenementCatalogueHandler(historique);
        consultation = new ConsulterStatistiquesHandler(historique);
    }

    @Test
    void parDefautToutEstAZero() {
        assertEquals(StatistiquesCatalogue.vide(), consultation.executer());
    }

    @Test
    void compteLesModelesParCategorieEtParVendeurEtLesVariants() {
        UUID visseuse = UUID.randomUUID();
        UUID tshirt = UUID.randomUUID();
        UUID perceuse = UUID.randomUUID();
        enregistrement.executer(new ModeleSoumis("evt-1", visseuse, QUAND, "Visseuse HD", "outillage", "darty"));
        enregistrement.executer(new ModeleSoumis("evt-2", perceuse, QUAND, "Perceuse", "outillage", "leroy"));
        enregistrement.executer(new ModeleSoumis("evt-3", tshirt, QUAND, "T-shirt", "vetements", "darty"));
        enregistrement.executer(new VariantAjoute("evt-4", tshirt, QUAND));
        enregistrement.executer(new VariantAjoute("evt-5", tshirt, QUAND));

        StatistiquesCatalogue statistiques = consultation.executer();

        assertEquals(Map.of("outillage", 2L, "vetements", 1L), statistiques.modelesParCategorie());
        assertEquals(Map.of("darty", 2L, "leroy", 1L), statistiques.modelesParVendeur());
        assertEquals(2, statistiques.variants());
    }

    @Test
    void unEvenementRejoueNeFausePasLesComptes() {
        UUID visseuse = UUID.randomUUID();
        ModeleSoumis evenement = new ModeleSoumis("evt-1", visseuse, QUAND, "Visseuse HD", "outillage", "darty");
        enregistrement.executer(evenement);
        enregistrement.executer(evenement);

        assertEquals(Map.of("outillage", 1L), consultation.executer().modelesParCategorie());
    }
}