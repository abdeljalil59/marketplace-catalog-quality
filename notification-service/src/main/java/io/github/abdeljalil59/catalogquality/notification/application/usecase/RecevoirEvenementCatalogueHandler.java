package io.github.abdeljalil59.catalogquality.notification.application.usecase;

import io.github.abdeljalil59.catalogquality.notification.application.port.in.EvenementADiffuser;
import io.github.abdeljalil59.catalogquality.notification.application.port.in.EvenementCatalogue;
import io.github.abdeljalil59.catalogquality.notification.application.port.in.ModeleSoumisRecu;
import io.github.abdeljalil59.catalogquality.notification.application.port.in.PlanifierLivraison;
import io.github.abdeljalil59.catalogquality.notification.application.port.in.RecevoirEvenementCatalogue;
import io.github.abdeljalil59.catalogquality.notification.application.port.in.VariantAjouteRecu;
import io.github.abdeljalil59.catalogquality.notification.application.port.out.RegistreModeles;

public class RecevoirEvenementCatalogueHandler implements RecevoirEvenementCatalogue {

    private final RegistreModeles registre;
    private final PlanifierLivraison planifier;

    public RecevoirEvenementCatalogueHandler(RegistreModeles registre, PlanifierLivraison planifier) {
        this.registre = registre;
        this.planifier = planifier;
    }

    @Override
    public void recevoir(EvenementCatalogue evenement) {
        switch (evenement) {
            case ModeleSoumisRecu soumis -> {
                registre.enregistrer(soumis.modeleId(), soumis.vendeur());
                planifier.planifier(new EvenementADiffuser(
                        soumis.evenementId(), soumis.vendeur(), soumis.corps()));
            }
            case VariantAjouteRecu ajoute -> registre.vendeurDe(ajoute.modeleId()).ifPresent(
                    vendeur -> planifier.planifier(new EvenementADiffuser(
                            ajoute.evenementId(), vendeur, ajoute.corps())));
        }
    }
}