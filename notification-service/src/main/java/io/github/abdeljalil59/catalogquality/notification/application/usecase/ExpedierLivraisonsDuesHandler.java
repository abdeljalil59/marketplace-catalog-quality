package io.github.abdeljalil59.catalogquality.notification.application.usecase;

import io.github.abdeljalil59.catalogquality.notification.application.port.in.ExpedierLivraisonsDues;
import io.github.abdeljalil59.catalogquality.notification.application.port.out.AbonnementRepository;
import io.github.abdeljalil59.catalogquality.notification.application.port.out.EnvoiWebhook;
import io.github.abdeljalil59.catalogquality.notification.application.port.out.LivraisonRepository;
import io.github.abdeljalil59.catalogquality.notification.application.port.out.ResultatEnvoi;
import io.github.abdeljalil59.catalogquality.notification.domain.Abonnement;
import io.github.abdeljalil59.catalogquality.notification.domain.Livraison;
import io.github.abdeljalil59.catalogquality.notification.domain.SignatureWebhook;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public class ExpedierLivraisonsDuesHandler implements ExpedierLivraisonsDues {

    private static final int TAILLE_DU_LOT = 50;

    private final AbonnementRepository abonnements;
    private final LivraisonRepository livraisons;
    private final EnvoiWebhook envoi;
    private final Clock horloge;

    public ExpedierLivraisonsDuesHandler(
            AbonnementRepository abonnements, LivraisonRepository livraisons,
            EnvoiWebhook envoi, Clock horloge) {
        this.abonnements = abonnements;
        this.livraisons = livraisons;
        this.envoi = envoi;
        this.horloge = horloge;
    }

    @Override
    public int expedier() {
        Instant maintenant = horloge.instant();
        List<Livraison> dues = livraisons.trouverDues(maintenant, TAILLE_DU_LOT);
        for (Livraison livraison : dues) {
            traiter(livraison, maintenant);
            livraisons.sauvegarder(livraison);
        }
        return dues.size();
    }

    private void traiter(Livraison livraison, Instant maintenant) {
        Optional<Abonnement> abonnement = abonnements.trouverParVendeur(livraison.vendeur());
        if (abonnement.isEmpty()) {
            livraison.marquerEnEchec("Aucun abonnement pour le vendeur " + livraison.vendeur(), maintenant);
            return;
        }
        ResultatEnvoi resultat;
        try {
            long horodatage = maintenant.getEpochSecond();
            String signature = SignatureWebhook.signer(abonnement.get().secret(), horodatage, livraison.corps());
            resultat = envoi.envoyer(livraison.url(), livraison.corps(), horodatage, signature);
        } catch (RuntimeException e) {
            resultat = ResultatEnvoi.echec("Erreur d'envoi : " + e.getMessage());
        }
        if (resultat.reussi()) {
            livraison.marquerLivree();
        } else {
            livraison.marquerEnEchec(resultat.erreur(), maintenant);
        }
    }
}