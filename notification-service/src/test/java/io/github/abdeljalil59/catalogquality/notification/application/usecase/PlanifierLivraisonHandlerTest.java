package io.github.abdeljalil59.catalogquality.notification.application.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.abdeljalil59.catalogquality.notification.application.port.in.EvenementADiffuser;
import io.github.abdeljalil59.catalogquality.notification.domain.Abonnement;
import io.github.abdeljalil59.catalogquality.notification.domain.Livraison;
import io.github.abdeljalil59.catalogquality.notification.domain.StatutLivraison;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PlanifierLivraisonHandlerTest {

    private static final Instant T0 = Instant.parse("2026-12-15T10:00:00Z");

    private AbonnementsEnMemoire abonnements;
    private LivraisonsEnMemoire livraisons;
    private PlanifierLivraisonHandler handler;

    @BeforeEach
    void preparer() {
        abonnements = new AbonnementsEnMemoire();
        livraisons = new LivraisonsEnMemoire();
        handler = new PlanifierLivraisonHandler(
                abonnements, livraisons, Clock.fixed(T0, ZoneOffset.UTC));
    }

    @Test
    void unVendeurAbonneRecoitUneLivraisonEnAttenteImmediatementDue() {
        abonnements.ajouter(new Abonnement("vendeur-1", "https://vendeur-1.example/webhook", "secret"));

        handler.planifier(new EvenementADiffuser("evt-1", "vendeur-1", "{\"a\":1}"));

        assertEquals(1, livraisons.toutes().size());
        Livraison livraison = livraisons.toutes().get(0);
        assertEquals("evt-1", livraison.evenementId());
        assertEquals("https://vendeur-1.example/webhook", livraison.url());
        assertEquals("{\"a\":1}", livraison.corps());
        assertEquals(StatutLivraison.EN_ATTENTE, livraison.statut());
        assertTrue(livraison.estDue(T0));
    }

    @Test
    void unVendeurSansAbonnementNeRecoitRien() {
        handler.planifier(new EvenementADiffuser("evt-1", "vendeur-1", "{}"));

        assertTrue(livraisons.toutes().isEmpty());
    }

    @Test
    void lePremierEvenementRecuDeuxFoisNeCreeQuUneSeuleLivraison() {
        abonnements.ajouter(new Abonnement("vendeur-1", "https://x", "secret"));
        EvenementADiffuser evenement = new EvenementADiffuser("evt-1", "vendeur-1", "{}");

        handler.planifier(evenement);
        handler.planifier(evenement);
        handler.planifier(new EvenementADiffuser("evt-2", "vendeur-1", "{}"));

        assertEquals(2, livraisons.toutes().size());
    }
}