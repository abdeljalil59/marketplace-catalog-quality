package io.github.abdeljalil59.catalogquality.reporting.application.port.out;

import io.github.abdeljalil59.catalogquality.reporting.domain.EvenementCatalogue;
import io.github.abdeljalil59.catalogquality.reporting.domain.StatistiquesCatalogue;

public interface EntrepotHistorique {

    boolean contient(String evenementId);

    void ajouter(EvenementCatalogue evenement);

    StatistiquesCatalogue statistiques();
}