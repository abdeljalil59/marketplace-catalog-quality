package io.github.abdeljalil59.catalogquality.reporting.application.port.in;

import io.github.abdeljalil59.catalogquality.reporting.domain.EvenementCatalogue;

public interface EnregistrerEvenementCatalogue {

    Enregistrement executer(EvenementCatalogue evenement);

    enum Enregistrement {
        NOUVEAU,
        DEJA_ENREGISTRE
    }
}