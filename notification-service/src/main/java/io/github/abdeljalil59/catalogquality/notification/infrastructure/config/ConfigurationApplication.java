package io.github.abdeljalil59.catalogquality.notification.infrastructure.config;

import io.github.abdeljalil59.catalogquality.notification.application.port.in.ExpedierLivraisonsDues;
import io.github.abdeljalil59.catalogquality.notification.application.port.in.PlanifierLivraison;
import io.github.abdeljalil59.catalogquality.notification.application.port.in.RecevoirEvenementCatalogue;
import io.github.abdeljalil59.catalogquality.notification.application.port.out.AbonnementRepository;
import io.github.abdeljalil59.catalogquality.notification.application.port.out.EnvoiWebhook;
import io.github.abdeljalil59.catalogquality.notification.application.port.out.LivraisonRepository;
import io.github.abdeljalil59.catalogquality.notification.application.port.out.RegistreModeles;
import io.github.abdeljalil59.catalogquality.notification.application.usecase.ExpedierLivraisonsDuesHandler;
import io.github.abdeljalil59.catalogquality.notification.application.usecase.PlanifierLivraisonHandler;
import io.github.abdeljalil59.catalogquality.notification.application.usecase.RecevoirEvenementCatalogueHandler;
import io.github.abdeljalil59.catalogquality.notification.infrastructure.adapter.in.kafka.ListenerEvenementsCatalogue;
import io.github.abdeljalil59.catalogquality.notification.infrastructure.adapter.in.kafka.TraducteurEvenementCatalogue;
import io.github.abdeljalil59.catalogquality.notification.infrastructure.adapter.in.scheduler.PlanificateurLivraisons;
import io.github.abdeljalil59.catalogquality.notification.infrastructure.adapter.out.http.EnvoiWebhookHttp;
import io.github.abdeljalil59.catalogquality.notification.infrastructure.adapter.out.postgres.AbonnementRepositoryPostgres;
import io.github.abdeljalil59.catalogquality.notification.infrastructure.adapter.out.postgres.LivraisonRepositoryPostgres;
import io.github.abdeljalil59.catalogquality.notification.infrastructure.adapter.out.postgres.RegistreModelesPostgres;
import java.time.Clock;
import java.time.Duration;
import javax.sql.DataSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
public class ConfigurationApplication {

    @Bean
    public Clock horloge() {
        return Clock.systemUTC();
    }

    @Bean
    public JdbcTemplate jdbcTemplate(DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }

    // ----- adaptateurs de sortie -----

    @Bean
    public AbonnementRepository abonnementRepository(JdbcTemplate jdbc) {
        return new AbonnementRepositoryPostgres(jdbc);
    }

    @Bean
    public LivraisonRepository livraisonRepository(JdbcTemplate jdbc) {
        return new LivraisonRepositoryPostgres(jdbc);
    }

    @Bean
    public RegistreModeles registreModeles(JdbcTemplate jdbc) {
        return new RegistreModelesPostgres(jdbc);
    }

    @Bean
    public EnvoiWebhook envoiWebhook(@Value("${notification.webhooks.delai-reponse:PT5S}") Duration delai) {
        return new EnvoiWebhookHttp(delai);
    }

    // ----- cas d'usage -----

    @Bean
    public PlanifierLivraison planifierLivraison(
            AbonnementRepository abonnements, LivraisonRepository livraisons, Clock horloge) {
        return new PlanifierLivraisonHandler(abonnements, livraisons, horloge);
    }

    @Bean
    public ExpedierLivraisonsDues expedierLivraisonsDues(
            AbonnementRepository abonnements, LivraisonRepository livraisons,
            EnvoiWebhook envoi, Clock horloge) {
        return new ExpedierLivraisonsDuesHandler(abonnements, livraisons, envoi, horloge);
    }

    @Bean
    public RecevoirEvenementCatalogue recevoirEvenementCatalogue(
            RegistreModeles registre, PlanifierLivraison planifier) {
        return new RecevoirEvenementCatalogueHandler(registre, planifier);
    }

    // ----- adaptateurs d'entrée -----

    @Bean
    public TraducteurEvenementCatalogue traducteurEvenementCatalogue() {
        return new TraducteurEvenementCatalogue();
    }

    @Bean
    public ListenerEvenementsCatalogue listenerEvenementsCatalogue(
            TraducteurEvenementCatalogue traducteur, RecevoirEvenementCatalogue recevoir) {
        return new ListenerEvenementsCatalogue(traducteur, recevoir);
    }

    @Bean
    public PlanificateurLivraisons planificateurLivraisons(ExpedierLivraisonsDues expedier) {
        return new PlanificateurLivraisons(expedier);
    }
}