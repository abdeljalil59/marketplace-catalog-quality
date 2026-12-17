package io.github.abdeljalil59.catalogquality.reporting.infrastructure.adapter.in.rest;

import io.github.abdeljalil59.catalogquality.reporting.application.port.in.ConsulterStatistiques;
import io.github.abdeljalil59.catalogquality.reporting.domain.StatistiquesCatalogue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class StatistiquesController {

    private final ConsulterStatistiques consulter;

    public StatistiquesController(ConsulterStatistiques consulter) {
        this.consulter = consulter;
    }

    @GetMapping("/statistiques")
    public StatistiquesCatalogue statistiques() {
        return consulter.executer();
    }
}