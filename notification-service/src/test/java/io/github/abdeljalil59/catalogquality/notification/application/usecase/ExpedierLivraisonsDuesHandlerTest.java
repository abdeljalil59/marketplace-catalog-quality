package io.github.abdeljalil59.catalogquality.notification.application.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.abdeljalil59.catalogquality.notification.application.port.out.ResultatEnvoi;
import io.github.abdeljalil59.catalogquality.notification.domain.Abonnement;
import io.github.abdeljalil59.catalogquality.notification.domain.Livraison;
import io.github.abdeljalil59.catalogquality.notification.domain.SignatureWebhook;
import io.github.abdeljalil59.catalogquality.notification.domain.StatutLivraison;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ExpedierLivraisonsDuesHandlerTest {

    private static final Instant T0 = Instant.parse("2026-12-15T10:00:00Z");

    private AbonnementsEnMemoire abonnements;
    private LivraisonsEnMemoire livraisons;
    private EnvoiEspion envoi;

    @BeforeEach
    void preparer() {
        abonnements = new AbonnementsEnMemoire();
        livraisons = new LivraisonsEnMemoire();
        envoi = new EnvoiEspion();
        abonnements.ajouter(new Abonnement("vendeur-1", "https://v1.example/webhook", "secret-1"));
        abonnements.ajouter(new Abonnement("vendeur-2", "https://v2.example/webhook", "secret-2"));
    }

    private ExpedierLivraisonsDuesHandler handlerA(Instant instant) {
        return new ExpedierLivraisonsDuesHandler(
                abonnements, livraisons, envoi, Clock.fixed(instant, ZoneOffset.UTC));
    }

    private Livraison ajouterLivraison(String evenementId, String vendeur, String url) {
        Livraison livraison = Livraison.planifier(evenementId, vendeur, url, "{\"id\":\"" + evenementId + "\"}", T0);
        livraisons.sauvegarder(livraison);
        return livraison;
    }

    @Test
    void uneLivraisonDueEstEnvoyeeAvecUneSignatureValideEtMarqueeLivree() {
        Livraison livraison = ajouterLivraison("evt-1", "vendeur-1", "https://v1.example/webhook");

        int traitees = handlerA(T0).expedier();

        assertEquals(1, traitees);
        EnvoiEspion.Appel appel = envoi.appels.get(0);
        assertEquals("https://v1.example/webhook", appel.url());
        assertEquals("{\"id\":\"evt-1\"}", appel.corps());
        assertEquals(T0.getEpochSecond(), appel.horodatage());
        assertTrue(SignatureWebhook.verifier("secret-1", appel.horodatage(), appel.corps(), appel.signature()));
        assertEquals(StatutLivraison.LIVREE, livraison.statut());
    }

    @Test
    void unEchecDEnvoiLaisseLaLivraisonEnAttenteAvecSonErreur() {
        Livraison livraison = ajouterLivraison("evt-1", "vendeur-1", "https://v1.example/webhook");
        envoi.reponse = ResultatEnvoi.echec("HTTP 503");

        handlerA(T0).expedier();

        assertEquals(StatutLivraison.EN_ATTENTE, livraison.statut());
        assertEquals("HTTP 503", livraison.derniereErreur());
        assertEquals(T0.plus(Duration.ofMinutes(1)), livraison.prochaineTentative());
    }

    @Test
    void laLivraisonEnEchecEstRetenteSeulementApresLeDelai() {
        Livraison livraison = ajouterLivraison("evt-1", "vendeur-1", "https://v1.example/webhook");
        envoi.reponse = ResultatEnvoi.echec("HTTP 503");
        handlerA(T0).expedier();
        envoi.reponse = ResultatEnvoi.succes();

        int troptot = handlerA(T0.plusSeconds(30)).expedier();
        int aTemps = handlerA(T0.plus(Duration.ofMinutes(1))).expedier();

        assertEquals(0, troptot);
        assertEquals(1, aTemps);
        assertEquals(2, envoi.appels.size());
        assertEquals(StatutLivraison.LIVREE, livraison.statut());
    }

    @Test
    void uneExceptionDeLAdaptateurNeBloquePasLesAutresLivraisons() {
        Livraison enPanne = ajouterLivraison("evt-1", "vendeur-1", "https://v1.example/webhook");
        Livraison saine = ajouterLivraison("evt-2", "vendeur-2", "https://v2.example/webhook");
        envoi.urlQuiLeveUneException = "https://v1.example/webhook";

        int traitees = handlerA(T0).expedier();

        assertEquals(2, traitees);
        assertEquals(StatutLivraison.EN_ATTENTE, enPanne.statut());
        assertTrue(enPanne.derniereErreur().contains("panne"));
        assertEquals(StatutLivraison.LIVREE, saine.statut());
    }

    @Test
    void sansAbonnementLaLivraisonEchoueSansRienEnvoyer() {
        Livraison livraison = ajouterLivraison("evt-1", "vendeur-1", "https://v1.example/webhook");
        abonnements.supprimer("vendeur-1");

        handlerA(T0).expedier();

        assertTrue(envoi.appels.isEmpty());
        assertEquals(StatutLivraison.EN_ATTENTE, livraison.statut());
        assertTrue(livraison.derniereErreur().contains("Aucun abonnement"));
    }
}