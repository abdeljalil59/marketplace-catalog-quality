package io.github.abdeljalil59.catalogquality.reporting.application;

import io.github.abdeljalil59.catalogquality.reporting.application.port.in.EnregistrerEvenementCatalogue;
import io.github.abdeljalil59.catalogquality.reporting.application.port.out.EntrepotHistorique;
import io.github.abdeljalil59.catalogquality.reporting.domain.EvenementCatalogue;

public class EnregistrerEvenementCatalogueHandler implements EnregistrerEvenementCatalogue {

    private final EntrepotHistorique historique;

    public EnregistrerEvenementCatalogueHandler(EntrepotHistorique historique) {
        this.historique = historique;
    }

    @Override
    public Enregistrement executer(EvenementCatalogue evenement) {
        if (historique.contient(evenement.evenementId())) {
            return Enregistrement.DEJA_ENREGISTRE;
        }
        historique.ajouter(evenement);
        return Enregistrement.NOUVEAU;
    }
}