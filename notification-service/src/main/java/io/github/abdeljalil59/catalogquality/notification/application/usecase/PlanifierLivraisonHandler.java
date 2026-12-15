package io.github.abdeljalil59.catalogquality.notification.application.usecase;

import io.github.abdeljalil59.catalogquality.notification.application.port.in.EvenementADiffuser;
import io.github.abdeljalil59.catalogquality.notification.application.port.in.PlanifierLivraison;
import io.github.abdeljalil59.catalogquality.notification.application.port.out.AbonnementRepository;
import io.github.abdeljalil59.catalogquality.notification.application.port.out.LivraisonRepository;
import io.github.abdeljalil59.catalogquality.notification.domain.Abonnement;
import io.github.abdeljalil59.catalogquality.notification.domain.Livraison;
import java.time.Clock;
import java.util.Optional;

public class PlanifierLivraisonHandler implements PlanifierLivraison {

    private final AbonnementRepository abonnements;
    private final LivraisonRepository livraisons;
    private final Clock horloge;

    public PlanifierLivraisonHandler(
            AbonnementRepository abonnements, LivraisonRepository livraisons, Clock horloge) {
        this.abonnements = abonnements;
        this.livraisons = livraisons;
        this.horloge = horloge;
    }

    @Override
    public void planifier(EvenementADiffuser evenement) {
        Optional<Abonnement> abonnement = abonnements.trouverParVendeur(evenement.vendeur());
        if (abonnement.isEmpty()) {
            return;
        }
        if (livraisons.existe(evenement.evenementId(), evenement.vendeur())) {
            return;
        }
        livraisons.sauvegarder(Livraison.planifier(
                evenement.evenementId(),
                evenement.vendeur(),
                abonnement.get().url(),
                evenement.corps(),
                horloge.instant()));
    }
}