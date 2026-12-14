package io.github.abdeljalil59.catalogquality.quality.application.usecase;

import io.github.abdeljalil59.catalogquality.quality.application.ModeleInconnu;
import io.github.abdeljalil59.catalogquality.quality.application.port.in.EvenementCatalogue;
import io.github.abdeljalil59.catalogquality.quality.application.port.in.ModeleSoumisRecu;
import io.github.abdeljalil59.catalogquality.quality.application.port.in.TraiterEvenementCatalogue;
import io.github.abdeljalil59.catalogquality.quality.application.port.in.VariantAjouteRecu;
import io.github.abdeljalil59.catalogquality.quality.application.port.out.EvaluationRepository;
import io.github.abdeljalil59.catalogquality.quality.application.port.out.EvenementsTraites;
import io.github.abdeljalil59.catalogquality.quality.domain.EvaluationQualite;

public class TraiterEvenementCatalogueHandler implements TraiterEvenementCatalogue {

    private final EvaluationRepository evaluations;
    private final EvenementsTraites evenementsTraites;

    public TraiterEvenementCatalogueHandler(
            EvaluationRepository evaluations, EvenementsTraites evenementsTraites) {
        this.evaluations = evaluations;
        this.evenementsTraites = evenementsTraites;
    }

    @Override
    public void traiter(EvenementCatalogue evenement) {
        if (evenementsTraites.dejaTraite(evenement.eventId())) {
            return;
        }
        switch (evenement) {
            case ModeleSoumisRecu soumis -> evaluations.sauvegarder(
                    EvaluationQualite.creer(soumis.modeleId(), soumis.nom(), soumis.attributs()));
            case VariantAjouteRecu ajoute -> {
                EvaluationQualite evaluation = evaluations.trouverParModeleId(ajoute.modeleId())
                        .orElseThrow(() -> new ModeleInconnu(ajoute.modeleId()));
                evaluation.ajouterVariant();
                evaluations.sauvegarder(evaluation);
            }
        }
        evenementsTraites.marquerTraite(evenement.eventId());
    }
}