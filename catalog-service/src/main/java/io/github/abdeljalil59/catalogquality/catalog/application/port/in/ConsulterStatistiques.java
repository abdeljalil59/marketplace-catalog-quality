package io.github.abdeljalil59.catalogquality.catalog.application.port.in;

import io.github.abdeljalil59.catalogquality.catalog.application.query.StatistiqueCategorie;
import java.util.List;

public interface ConsulterStatistiques {

    List<StatistiqueCategorie> consulter();
}