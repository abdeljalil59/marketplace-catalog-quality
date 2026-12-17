package io.github.abdeljalil59.catalogquality.reporting.application;

import io.github.abdeljalil59.catalogquality.reporting.application.port.in.EnregistrerEvenementCatalogue.Enregistrement;
import io.github.abdeljalil59.catalogquality.reporting.domain.EvenementCatalogue.ModeleSoumis;
import io.github.abdeljalil59.catalogquality.reporting.domain.EvenementCatalogue.VariantAjoute;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EnregistrerEvenementCatalogueHandlerTest {

    private static final UUID MODELE = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final Instant QUAND = Instant.parse("2026-12-17T09:00:00Z");

    private EntrepotHistoriqueEnMemoire historique;
    private EnregistrerEvenementCatalogueHandler handler;

    @BeforeEach
    void preparer() {
        historique = new EntrepotHistoriqueEnMemoire();
        handler = new EnregistrerEvenementCatalogueHandler(historique);
    }

    private static ModeleSoumis modeleSoumis(String evenementId) {
        return new ModeleSoumis(evenementId, MODELE, QUAND, "Visseuse HD", "outillage", "darty");
    }

    @Test
    void enregistreUnNouvelEvenement() {
        Enregistrement resultat = handler.executer(modeleSoumis("evt-1"));

        assertEquals(Enregistrement.NOUVEAU, resultat);
        assertEquals(1, historique.nombreDeLignes());
    }

    @Test
    void ignoreUnEvenementDejaRecu() {
        handler.executer(modeleSoumis("evt-1"));

        Enregistrement resultat = handler.executer(modeleSoumis("evt-1"));

        assertEquals(Enregistrement.DEJA_ENREGISTRE, resultat);
        assertEquals(1, historique.nombreDeLignes());
    }

    @Test
    void enregistreDesEvenementsDifferents() {
        handler.executer(modeleSoumis("evt-1"));
        handler.executer(new VariantAjoute("evt-2", MODELE, QUAND));

        assertEquals(2, historique.nombreDeLignes());
    }
}