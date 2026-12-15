package io.github.abdeljalil59.catalogquality.notification.domain;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class AbonnementTest {

    @Test
    void refuseLesChampsVides() {
        assertThrows(IllegalArgumentException.class, () -> new Abonnement(" ", "https://x", "s"));
        assertThrows(IllegalArgumentException.class, () -> new Abonnement("v", null, "s"));
        assertThrows(IllegalArgumentException.class, () -> new Abonnement("v", "https://x", ""));
    }

    @Test
    void leSecretNApparaitPasDansLeTexteAffiche() {
        String texte = new Abonnement("vendeur-1", "https://x", "tres-secret").toString();

        assertFalse(texte.contains("tres-secret"));
        assertTrue(texte.contains("vendeur-1"));
    }
}