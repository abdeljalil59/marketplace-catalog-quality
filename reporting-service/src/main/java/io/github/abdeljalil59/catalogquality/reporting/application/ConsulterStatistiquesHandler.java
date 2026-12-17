package io.github.abdeljalil59.catalogquality.reporting.application;

import io.github.abdeljalil59.catalogquality.reporting.application.port.in.ConsulterStatistiques;
import io.github.abdeljalil59.catalogquality.reporting.application.port.out.EntrepotHistorique;
import io.github.abdeljalil59.catalogquality.reporting.domain.StatistiquesCatalogue;

public class ConsulterStatistiquesHandler implements ConsulterStatistiques {

    private final EntrepotHistorique historique;

    public ConsulterStatistiquesHandler(EntrepotHistorique historique) {
        this.historique = historique;
    }

    @Override
    public StatistiquesCatalogue executer() {
        return historique.statistiques();
    }
}