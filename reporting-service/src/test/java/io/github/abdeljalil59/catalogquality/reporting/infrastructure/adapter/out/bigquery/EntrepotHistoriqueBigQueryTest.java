package io.github.abdeljalil59.catalogquality.reporting.infrastructure.adapter.out.bigquery;

import com.google.cloud.NoCredentials;
import com.google.cloud.bigquery.BigQuery;
import com.google.cloud.bigquery.BigQueryOptions;
import io.github.abdeljalil59.catalogquality.reporting.application.EnregistrerEvenementCatalogueHandler;
import io.github.abdeljalil59.catalogquality.reporting.application.port.in.EnregistrerEvenementCatalogue.Enregistrement;
import io.github.abdeljalil59.catalogquality.reporting.domain.EvenementCatalogue.ModeleSoumis;
import io.github.abdeljalil59.catalogquality.reporting.domain.EvenementCatalogue.VariantAjoute;
import io.github.abdeljalil59.catalogquality.reporting.domain.StatistiquesCatalogue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.testcontainers.gcloud.BigQueryEmulatorContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers
class EntrepotHistoriqueBigQueryTest {

    private static final Instant QUAND = Instant.parse("2026-12-17T09:00:00Z");

    @Container
    private static final BigQueryEmulatorContainer EMULATEUR =
            new BigQueryEmulatorContainer("ghcr.io/goccy/bigquery-emulator:0.6.5");

    private EntrepotHistoriqueBigQuery entrepot;

    @BeforeEach
    void preparer() {
        String url = EMULATEUR.getEmulatorHttpEndpoint();
        BigQuery bigQuery = BigQueryOptions.newBuilder()
                .setProjectId(EMULATEUR.getProjectId())
                .setHost(url)
                .setLocation(url)
                .setCredentials(NoCredentials.getInstance())
                .build()
                .getService();
        String table = "evenements_" + UUID.randomUUID().toString().replace("-", "_");
        entrepot = new EntrepotHistoriqueBigQuery(bigQuery, "reporting", table);
        entrepot.initialiser();
    }

    private static ModeleSoumis modele(String evenementId, UUID modeleId, String categorie, String vendeur) {
        return new ModeleSoumis(evenementId, modeleId, QUAND, "Produit", categorie, vendeur);
    }

    @Test
    void unEvenementInconnuNEstPasContenu() {
        assertFalse(entrepot.contient("evt-inconnu"));
    }

    @Test
    void unModeleAjouteEstRetrouve() {
        entrepot.ajouter(modele("evt-1", UUID.randomUUID(), "outillage", "darty"));

        assertTrue(entrepot.contient("evt-1"));
    }

    @Test
    void unVariantAjouteEstEnregistreSansVendeurNiCategorie() {
        entrepot.ajouter(new VariantAjoute("evt-2", UUID.randomUUID(), QUAND));

        assertTrue(entrepot.contient("evt-2"));
        assertEquals(1, entrepot.statistiques().variants());
    }

    @Test
    void auDebutLesStatistiquesSontVides() {
        assertEquals(StatistiquesCatalogue.vide(), entrepot.statistiques());
    }

    @Test
    void lesStatistiquesSontCalculeesParLEntrepot() {
        UUID tshirt = UUID.randomUUID();
        entrepot.ajouter(modele("evt-1", UUID.randomUUID(), "outillage", "darty"));
        entrepot.ajouter(modele("evt-2", UUID.randomUUID(), "outillage", "leroy"));
        entrepot.ajouter(modele("evt-3", tshirt, "vetements", "darty"));
        entrepot.ajouter(new VariantAjoute("evt-4", tshirt, QUAND));
        entrepot.ajouter(new VariantAjoute("evt-5", tshirt, QUAND));

        StatistiquesCatalogue statistiques = entrepot.statistiques();

        assertEquals(Map.of("outillage", 2L, "vetements", 1L), statistiques.modelesParCategorie());
        assertEquals(Map.of("darty", 2L, "leroy", 1L), statistiques.modelesParVendeur());
        assertEquals(2, statistiques.variants());
    }

    @Test
    void initialiserDeuxFoisNeCassePasLaTable() {
        entrepot.ajouter(modele("evt-1", UUID.randomUUID(), "outillage", "darty"));

        entrepot.initialiser();

        assertTrue(entrepot.contient("evt-1"));
    }

    @Test
    void unEvenementRejoueEstIgnoreParLeCasDUsage() {
        EnregistrerEvenementCatalogueHandler handler = new EnregistrerEvenementCatalogueHandler(entrepot);
        ModeleSoumis evenement = modele("evt-1", UUID.randomUUID(), "outillage", "darty");

        Enregistrement premier = handler.executer(evenement);
        Enregistrement second = handler.executer(evenement);

        assertEquals(Enregistrement.NOUVEAU, premier);
        assertEquals(Enregistrement.DEJA_ENREGISTRE, second);
        assertEquals(Map.of("outillage", 1L), entrepot.statistiques().modelesParCategorie());
    }
}