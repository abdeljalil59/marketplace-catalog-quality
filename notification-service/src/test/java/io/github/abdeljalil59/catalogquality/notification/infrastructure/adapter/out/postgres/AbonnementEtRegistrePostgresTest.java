package io.github.abdeljalil59.catalogquality.notification.infrastructure.adapter.out.postgres;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.abdeljalil59.catalogquality.notification.domain.Abonnement;
import java.util.Optional;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
class AbonnementEtRegistrePostgresTest {

    @Container
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    private AbonnementRepositoryPostgres abonnements;
    private RegistreModelesPostgres registre;

    @BeforeEach
    void preparer() {
        DriverManagerDataSource source = new DriverManagerDataSource(
                postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
        Flyway.configure().dataSource(source).load().migrate();
        JdbcTemplate jdbc = new JdbcTemplate(source);
        jdbc.execute("TRUNCATE abonnement, modele_vendeur");
        abonnements = new AbonnementRepositoryPostgres(jdbc);
        registre = new RegistreModelesPostgres(jdbc);
    }

    @Test
    void unAbonnementEnregistreEstRetrouveParVendeur() {
        abonnements.enregistrer(new Abonnement("vendeur-1", "https://v1.example/webhook", "secret-1"));

        assertEquals(
                new Abonnement("vendeur-1", "https://v1.example/webhook", "secret-1"),
                abonnements.trouverParVendeur("vendeur-1").orElseThrow());
        assertTrue(abonnements.trouverParVendeur("vendeur-2").isEmpty());
    }

    @Test
    void enregistrerDeNouveauUnAbonnementRemplaceSonUrlEtSonSecret() {
        abonnements.enregistrer(new Abonnement("vendeur-1", "https://ancienne.example", "ancien"));
        abonnements.enregistrer(new Abonnement("vendeur-1", "https://nouvelle.example", "nouveau"));

        assertEquals(
                new Abonnement("vendeur-1", "https://nouvelle.example", "nouveau"),
                abonnements.trouverParVendeur("vendeur-1").orElseThrow());
    }

    @Test
    void leRegistreRetrouveLeVendeurDUnModele() {
        registre.enregistrer("modele-1", "vendeur-1");

        assertEquals(Optional.of("vendeur-1"), registre.vendeurDe("modele-1"));
        assertTrue(registre.vendeurDe("modele-inconnu").isEmpty());
    }

    @Test
    void enregistrerDeNouveauUnModeleRemplaceSonVendeur() {
        registre.enregistrer("modele-1", "vendeur-1");
        registre.enregistrer("modele-1", "vendeur-2");

        assertEquals(Optional.of("vendeur-2"), registre.vendeurDe("modele-1"));
    }
}