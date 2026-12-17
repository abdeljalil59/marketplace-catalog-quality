package io.github.abdeljalil59.catalogquality.reporting.infrastructure.config;

import com.google.cloud.NoCredentials;
import com.google.cloud.bigquery.BigQuery;
import com.google.cloud.bigquery.BigQueryOptions;
import io.github.abdeljalil59.catalogquality.reporting.application.ConsulterStatistiquesHandler;
import io.github.abdeljalil59.catalogquality.reporting.application.EnregistrerEvenementCatalogueHandler;
import io.github.abdeljalil59.catalogquality.reporting.application.port.in.ConsulterStatistiques;
import io.github.abdeljalil59.catalogquality.reporting.application.port.in.EnregistrerEvenementCatalogue;
import io.github.abdeljalil59.catalogquality.reporting.application.port.out.EntrepotHistorique;
import io.github.abdeljalil59.catalogquality.reporting.infrastructure.adapter.in.kafka.ListenerEvenementsCatalogue;
import io.github.abdeljalil59.catalogquality.reporting.infrastructure.adapter.in.kafka.TraducteurEvenementCatalogue;
import io.github.abdeljalil59.catalogquality.reporting.infrastructure.adapter.out.bigquery.EntrepotHistoriqueBigQuery;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ConfigurationApplication {

    // ----- BigQuery : l'émulateur si une adresse est donnée, le vrai service sinon -----

    @Bean
    public BigQuery bigQuery(
            @Value("${reporting.bigquery.project}") String projet,
            @Value("${reporting.bigquery.endpoint:}") String adresse) {
        BigQueryOptions.Builder options = BigQueryOptions.newBuilder().setProjectId(projet);
        if (!adresse.isBlank()) {
            options.setHost(adresse).setLocation(adresse).setCredentials(NoCredentials.getInstance());
        }
        return options.build().getService();
    }

    // ----- adaptateur de sortie -----

    @Bean(initMethod = "initialiser")
    public EntrepotHistoriqueBigQuery entrepotHistorique(
            BigQuery bigQuery,
            @Value("${reporting.bigquery.dataset}") String dataset,
            @Value("${reporting.bigquery.table}") String table) {
        return new EntrepotHistoriqueBigQuery(bigQuery, dataset, table);
    }

    // ----- cas d'usage -----

    @Bean
    public EnregistrerEvenementCatalogue enregistrerEvenementCatalogue(EntrepotHistorique historique) {
        return new EnregistrerEvenementCatalogueHandler(historique);
    }

    @Bean
    public ConsulterStatistiques consulterStatistiques(EntrepotHistorique historique) {
        return new ConsulterStatistiquesHandler(historique);
    }

    // ----- adaptateur d'entrée -----

    @Bean
    public TraducteurEvenementCatalogue traducteurEvenementCatalogue() {
        return new TraducteurEvenementCatalogue();
    }

    @Bean
    public ListenerEvenementsCatalogue listenerEvenementsCatalogue(
            TraducteurEvenementCatalogue traducteur, EnregistrerEvenementCatalogue enregistrement) {
        return new ListenerEvenementsCatalogue(traducteur, enregistrement);
    }
}