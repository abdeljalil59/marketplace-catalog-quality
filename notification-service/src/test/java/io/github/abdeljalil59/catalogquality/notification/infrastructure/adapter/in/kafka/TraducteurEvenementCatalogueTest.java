package io.github.abdeljalil59.catalogquality.notification.infrastructure.adapter.in.kafka;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.abdeljalil59.catalogquality.notification.application.port.in.ModeleSoumisRecu;
import io.github.abdeljalil59.catalogquality.notification.application.port.in.VariantAjouteRecu;
import org.junit.jupiter.api.Test;

class TraducteurEvenementCatalogueTest {

    private static final String MODELE_SOUMIS = """
            {"eventId":"evt-1","type":"ModeleSoumis","version":1,"aggregateId":"modele-1",\
            "occurredAt":"2026-12-15T10:00:00Z",\
            "data":{"nom":"Perceuse XR","categorie":"Outillage","vendeur":"vendeur-1",\
            "attributs":{"marque":"Bosch"},"axes":["couleur"]}}""";

    private static final String VARIANT_AJOUTE = """
            {"eventId":"evt-2","type":"VariantAjoute","version":1,"aggregateId":"modele-1",\
            "occurredAt":"2026-12-15T10:01:00Z","data":{"valeurs":{"couleur":"rouge"}}}""";

    private final TraducteurEvenementCatalogue traducteur = new TraducteurEvenementCatalogue();

    @Test
    void traduitUnModeleSoumisAvecSonVendeurEtLeMessageOriginal() {
        assertEquals(
                new ModeleSoumisRecu("evt-1", "modele-1", "vendeur-1", MODELE_SOUMIS),
                traducteur.traduire(MODELE_SOUMIS));
    }

    @Test
    void traduitUnVariantAjouteAvecLeMessageOriginal() {
        assertEquals(
                new VariantAjouteRecu("evt-2", "modele-1", VARIANT_AJOUTE),
                traducteur.traduire(VARIANT_AJOUTE));
    }

    @Test
    void unTypeInconnuEstUnMessageIllisible() {
        String json = MODELE_SOUMIS.replace("ModeleSoumis", "ModeleSupprime");

        assertThrows(MessageIllisible.class, () -> traducteur.traduire(json));
    }

    @Test
    void unJsonCasseEstUnMessageIllisible() {
        assertThrows(MessageIllisible.class, () -> traducteur.traduire("{pas du json"));
    }

    @Test
    void unTexteQuiNEstPasUnObjetEstUnMessageIllisible() {
        assertThrows(MessageIllisible.class, () -> traducteur.traduire("[1,2,3]"));
        assertThrows(MessageIllisible.class, () -> traducteur.traduire("null"));
    }

    @Test
    void unChampObligatoireManquantEstUnMessageIllisible() {
        String sansEventId = MODELE_SOUMIS.replace("\"eventId\":\"evt-1\",", "");
        String sansAggregateId = VARIANT_AJOUTE.replace("\"aggregateId\":\"modele-1\",", "");

        assertThrows(MessageIllisible.class, () -> traducteur.traduire(sansEventId));
        assertThrows(MessageIllisible.class, () -> traducteur.traduire(sansAggregateId));
    }

    @Test
    void unModeleSoumisSansVendeurOuSansDataEstUnMessageIllisible() {
        String sansVendeur = MODELE_SOUMIS.replace("\"vendeur\":\"vendeur-1\",", "");
        String sansData = "{\"eventId\":\"evt-1\",\"type\":\"ModeleSoumis\",\"aggregateId\":\"modele-1\"}";

        assertThrows(MessageIllisible.class, () -> traducteur.traduire(sansVendeur));
        assertThrows(MessageIllisible.class, () -> traducteur.traduire(sansData));
    }
}