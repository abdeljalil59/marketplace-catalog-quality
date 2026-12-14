package io.github.abdeljalil59.catalogquality.quality.infrastructure.adapter.in.kafka;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.abdeljalil59.catalogquality.quality.application.port.in.ModeleSoumisRecu;
import io.github.abdeljalil59.catalogquality.quality.application.port.in.VariantAjouteRecu;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class TraducteurEvenementCatalogueTest {

    private static final UUID MODELE_ID = UUID.fromString("093ceed4-5a60-4a03-8756-f2bed3fb97f0");

    private final TraducteurEvenementCatalogue traducteur = new TraducteurEvenementCatalogue();

    @Test
    void traduitUnMessageModeleSoumis() {
        String json = """
                {"eventId":"evt-1","type":"ModeleSoumis","version":1,
                 "aggregateId":"093ceed4-5a60-4a03-8756-f2bed3fb97f0",
                 "occurredAt":"2026-12-11T16:51:39.860Z",
                 "data":{"nom":"Perceuse XR","categorie":"Outillage","vendeur":"vendeur-1",
                         "attributs":{"marque":"Bosch"},"axes":["puissance","couleur"]}}
                """;

        assertEquals(
                new ModeleSoumisRecu("evt-1", MODELE_ID, "Perceuse XR", Map.of("marque", "Bosch")),
                traducteur.traduire(json));
    }

    @Test
    void traduitUnMessageVariantAjoute() {
        String json = """
                {"eventId":"evt-2","type":"VariantAjoute","version":1,
                 "aggregateId":"093ceed4-5a60-4a03-8756-f2bed3fb97f0",
                 "occurredAt":"2026-12-11T16:52:03.571Z",
                 "data":{"valeurs":{"puissance":"18 V","couleur":"rouge"}}}
                """;

        assertEquals(new VariantAjouteRecu("evt-2", MODELE_ID), traducteur.traduire(json));
    }

    @Test
    void unModeleSoumisSansAttributsDonneDesAttributsVides() {
        String json = """
                {"eventId":"evt-1","type":"ModeleSoumis","version":1,
                 "aggregateId":"093ceed4-5a60-4a03-8756-f2bed3fb97f0",
                 "data":{"nom":"Perceuse XR"}}
                """;

        assertEquals(
                new ModeleSoumisRecu("evt-1", MODELE_ID, "Perceuse XR", Map.of()),
                traducteur.traduire(json));
    }

    @Test
    void unTypeInconnuEstIllisible() {
        String json = """
                {"eventId":"evt-3","type":"ModeleSupprime","version":1,
                 "aggregateId":"093ceed4-5a60-4a03-8756-f2bed3fb97f0","data":{}}
                """;

        assertThrows(MessageIllisible.class, () -> traducteur.traduire(json));
    }

    @Test
    void unTexteQuiNEstPasDuJsonEstIllisible() {
        assertThrows(MessageIllisible.class, () -> traducteur.traduire("ceci n'est pas du json"));
    }

    @Test
    void unChampObligatoireManquantEstIllisible() {
        String json = """
                {"type":"VariantAjoute","version":1,
                 "aggregateId":"093ceed4-5a60-4a03-8756-f2bed3fb97f0","data":{}}
                """;

        assertThrows(MessageIllisible.class, () -> traducteur.traduire(json));
    }

    @Test
    void unAggregateIdQuiNEstPasUnUuidEstIllisible() {
        String json = """
                {"eventId":"evt-2","type":"VariantAjoute","version":1,
                 "aggregateId":"pas-un-uuid","data":{}}
                """;

        assertThrows(MessageIllisible.class, () -> traducteur.traduire(json));
    }
}