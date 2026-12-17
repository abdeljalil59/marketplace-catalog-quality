package io.github.abdeljalil59.catalogquality.reporting.infrastructure.adapter.in.kafka;

import io.github.abdeljalil59.catalogquality.reporting.domain.EvenementCatalogue;
import io.github.abdeljalil59.catalogquality.reporting.domain.EvenementCatalogue.ModeleSoumis;
import io.github.abdeljalil59.catalogquality.reporting.domain.EvenementCatalogue.VariantAjoute;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TraducteurEvenementCatalogueTest {

    private static final String MODELE = "11111111-1111-1111-1111-111111111111";
    private static final String DONNEES_MODELE = """
            {"nom":"Perceuse XR","categorie":"Outillage","vendeur":"vendeur-1",
             "attributs":{"marque":"Bosch"},"axes":["couleur"]}""";

    private final TraducteurEvenementCatalogue traducteur = new TraducteurEvenementCatalogue();

    private static String enveloppe(String type, String occurredAt, String data) {
        return """
                {"eventId":"evt-1","type":"%s","version":1,"aggregateId":"%s",
                 "occurredAt":"%s","data":%s}""".formatted(type, MODELE, occurredAt, data);
    }

    @Test
    void traduitUnModeleSoumis() {
        String json = enveloppe("ModeleSoumis", "2026-12-17T09:00:00Z", DONNEES_MODELE);

        EvenementCatalogue evenement = traducteur.traduire(json);

        ModeleSoumis modele = assertInstanceOf(evenement);
        assertEquals("evt-1", modele.evenementId());
        assertEquals(UUID.fromString(MODELE), modele.modeleId());
        assertEquals(Instant.parse("2026-12-17T09:00:00Z"), modele.survenuLe());
        assertEquals("Perceuse XR", modele.nom());
        assertEquals("Outillage", modele.categorie());
        assertEquals("vendeur-1", modele.vendeur());
    }

    @Test
    void traduitUnVariantAjoute() {
        String json = enveloppe("VariantAjoute", "2026-12-17T09:05:00Z", "{\"valeurs\":{\"couleur\":\"rouge\"}}");

        EvenementCatalogue evenement = traducteur.traduire(json);

        assertEquals(new VariantAjoute("evt-1", UUID.fromString(MODELE), Instant.parse("2026-12-17T09:05:00Z")),
                evenement);
    }

    @Test
    void accepteUnDecalageHoraireDansLaDate() {
        String json = enveloppe("VariantAjoute", "2026-12-17T10:00:00+01:00", "{}");

        EvenementCatalogue evenement = traducteur.traduire(json);

        assertEquals(Instant.parse("2026-12-17T09:00:00Z"), evenement.survenuLe());
    }

    @Test
    void refuseUnTypeInconnu() {
        MessageIllisible erreur = assertThrows(MessageIllisible.class,
                () -> traducteur.traduire(enveloppe("ModeleSupprime", "2026-12-17T09:00:00Z", "{}")));

        assertTrue(erreur.getMessage().contains("ModeleSupprime"));
    }

    @Test
    void refuseUnTexteQuiNEstPasDuJson() {
        assertThrows(MessageIllisible.class, () -> traducteur.traduire("pas du json"));
    }

    @Test
    void refuseUneEnveloppeSansIdentifiantDEvenement() {
        String json = """
                {"type":"VariantAjoute","aggregateId":"%s","occurredAt":"2026-12-17T09:00:00Z","data":{}}"""
                .formatted(MODELE);

        assertThrows(MessageIllisible.class, () -> traducteur.traduire(json));
    }

    @Test
    void refuseUnIdentifiantDeModeleQuiNEstPasUnUuid() {
        String json = """
                {"eventId":"evt-1","type":"VariantAjoute","aggregateId":"abc",
                 "occurredAt":"2026-12-17T09:00:00Z","data":{}}""";

        assertThrows(MessageIllisible.class, () -> traducteur.traduire(json));
    }

    @Test
    void refuseUneDateIllisible() {
        assertThrows(MessageIllisible.class,
                () -> traducteur.traduire(enveloppe("VariantAjoute", "hier", "{}")));
    }

    @Test
    void refuseUnModeleSoumisSansVendeur() {
        String donnees = "{\"nom\":\"Perceuse XR\",\"categorie\":\"Outillage\"}";

        assertThrows(MessageIllisible.class,
                () -> traducteur.traduire(enveloppe("ModeleSoumis", "2026-12-17T09:00:00Z", donnees)));
    }

    @Test
    void refuseUnModeleSoumisSansData() {
        String json = """
                {"eventId":"evt-1","type":"ModeleSoumis","aggregateId":"%s",
                 "occurredAt":"2026-12-17T09:00:00Z"}""".formatted(MODELE);

        assertThrows(MessageIllisible.class, () -> traducteur.traduire(json));
    }

    private static ModeleSoumis assertInstanceOf(EvenementCatalogue evenement) {
        assertTrue(evenement instanceof ModeleSoumis, "attendu un ModeleSoumis mais : " + evenement);
        return (ModeleSoumis) evenement;
    }
}