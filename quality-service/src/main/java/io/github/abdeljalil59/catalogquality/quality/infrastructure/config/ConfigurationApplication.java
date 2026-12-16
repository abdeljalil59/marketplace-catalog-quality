package io.github.abdeljalil59.catalogquality.quality.infrastructure.config;

import io.github.abdeljalil59.catalogquality.quality.application.port.in.TraiterEvenementCatalogue;
import io.github.abdeljalil59.catalogquality.quality.application.port.out.EvaluationRepository;
import io.github.abdeljalil59.catalogquality.quality.application.port.out.EvenementsTraites;
import io.github.abdeljalil59.catalogquality.quality.application.usecase.TraiterEvenementCatalogueHandler;
import io.github.abdeljalil59.catalogquality.quality.infrastructure.adapter.in.kafka.ListenerEvenementsCatalogue;
import io.github.abdeljalil59.catalogquality.quality.infrastructure.adapter.in.kafka.TraducteurEvenementCatalogue;
import io.github.abdeljalil59.catalogquality.quality.infrastructure.adapter.out.postgres.EvaluationRepositoryPostgres;
import io.github.abdeljalil59.catalogquality.quality.infrastructure.adapter.out.postgres.EvenementsTraitesPostgres;
import javax.sql.DataSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
public class ConfigurationApplication {

    @Bean
    public JdbcTemplate jdbcTemplate(DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }

    @Bean
    public PlatformTransactionManager transactionManager(DataSource dataSource) {
        return new DataSourceTransactionManager(dataSource);
    }

    // ----- adaptateurs de sortie -----

    @Bean
    public EvaluationRepository evaluationRepository(JdbcTemplate jdbc) {
        return new EvaluationRepositoryPostgres(jdbc);
    }

    @Bean
    public EvenementsTraites evenementsTraites(JdbcTemplate jdbc) {
        return new EvenementsTraitesPostgres(jdbc);
    }

    // ----- cas d'usage : le seul exposé est celui enveloppé dans une transaction -----

    @Bean
    public TraiterEvenementCatalogue traiterEvenementCatalogue(
            EvaluationRepository evaluations,
            EvenementsTraites evenementsTraites,
            PlatformTransactionManager transactionManager) {
        return new TraiterEvenementCatalogueTransactionnel(
                new TraiterEvenementCatalogueHandler(evaluations, evenementsTraites), transactionManager);
    }

    // ----- adaptateur d'entrée -----

    @Bean
    public TraducteurEvenementCatalogue traducteurEvenementCatalogue() {
        return new TraducteurEvenementCatalogue();
    }

    @Bean
    public ListenerEvenementsCatalogue listenerEvenementsCatalogue(
            TraducteurEvenementCatalogue traducteur, TraiterEvenementCatalogue traitement) {
        return new ListenerEvenementsCatalogue(traducteur, traitement);
    }
}