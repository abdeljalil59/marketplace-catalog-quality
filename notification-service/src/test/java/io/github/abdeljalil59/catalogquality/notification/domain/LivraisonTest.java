package io.github.abdeljalil59.catalogquality.notification.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class LivraisonTest {

    private static final Instant T0 = Instant.parse("2026-12-14T10:00:00Z");

    private static Livraison nouvelle() {
        return Livraison.planifier("evt-1", "vendeur-1", "https://vendeur.example/webhook", "{\"a\":1}", T0);
    }

    @Test
    void uneLivraisonPlanifieeEstEnAttenteEtDueImmediatement() {
        Livraison livraison = nouvelle();

        assertEquals(StatutLivraison.EN_ATTENTE, livraison.statut());
        assertEquals(0, livraison.tentatives());
        assertNull(livraison.derniereErreur());
        assertTrue(livraison.estDue(T0));
    }

    @Test
    void planifierRefuseLesChampsVides() {
        assertThrows(IllegalArgumentException.class,
                () -> Livraison.planifier(" ", "vendeur-1", "https://x", "{}", T0));
        assertThrows(IllegalArgumentException.class,
                () -> Livraison.planifier("evt-1", "", "https://x", "{}", T0));
        assertThrows(IllegalArgumentException.class,
                () -> Livraison.planifier("evt-1", "vendeur-1", null, "{}", T0));
        assertThrows(IllegalArgumentException.class,
                () -> Livraison.planifier("evt-1", "vendeur-1", "https://x", "  ", T0));
    }

    @Test
    void uneLivraisonReussieEstLivreeEtNEstPlusDue() {
        Livraison livraison = nouvelle();

        livraison.marquerLivree();

        assertEquals(StatutLivraison.LIVREE, livraison.statut());
        assertEquals(1, livraison.tentatives());
        assertFalse(livraison.estDue(T0.plus(Duration.ofDays(1))));
    }

    @Test
    void unPremierEchecProgrammeUneNouvelleTentativeDansUneMinute() {
        Livraison livraison = nouvelle();

        livraison.marquerEnEchec("HTTP 500", T0);

        assertEquals(StatutLivraison.EN_ATTENTE, livraison.statut());
        assertEquals(1, livraison.tentatives());
        assertEquals("HTTP 500", livraison.derniereErreur());
        assertEquals(T0.plus(Duration.ofMinutes(1)), livraison.prochaineTentative());
        assertFalse(livraison.estDue(T0.plusSeconds(30)));
        assertTrue(livraison.estDue(T0.plus(Duration.ofMinutes(1))));
    }

    @Test
    void quatreEchecsLaissentLaLivraisonEnAttenteAvecUneAttenteDeDeuxHeures() {
        Livraison livraison = nouvelle();

        for (int i = 0; i < 4; i++) {
            livraison.marquerEnEchec("timeout", T0);
        }

        assertEquals(StatutLivraison.EN_ATTENTE, livraison.statut());
        assertEquals(4, livraison.tentatives());
        assertEquals(T0.plus(Duration.ofHours(2)), livraison.prochaineTentative());
    }

    @Test
    void laCinquiemeTentativeEnEchecAbandonneLaLivraison() {
        Livraison livraison = nouvelle();

        for (int i = 0; i < 5; i++) {
            livraison.marquerEnEchec("timeout", T0);
        }

        assertEquals(StatutLivraison.ECHEC, livraison.statut());
        assertEquals(5, livraison.tentatives());
        assertFalse(livraison.estDue(T0.plus(Duration.ofDays(30))));
    }

    @Test
    void uneLivraisonTerminéeNePeutPlusEtreModifiee() {
        Livraison livree = nouvelle();
        livree.marquerLivree();

        assertThrows(IllegalStateException.class, livree::marquerLivree);
        assertThrows(IllegalStateException.class, () -> livree.marquerEnEchec("x", T0));
    }
}