package io.github.abdeljalil59.catalogquality.quality.infrastructure.adapter.out.postgres;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.abdeljalil59.catalogquality.quality.domain.Constat;
import io.github.abdeljalil59.catalogquality.quality.domain.EvaluationQualite;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
class EvaluationRepositoryPostgresTest {

    @Container
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    private JdbcTemplate jdbc;
    private EvaluationRepositoryPostgres repository;

    @BeforeEach
    void preparer() {
        DataSource dataSource = new DriverManagerDataSource(
                postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
        Flyway.configure().dataSource(dataSource).load().migrate();
        jdbc = new JdbcTemplate(dataSource);
        jdbc.update("DELETE FROM evaluation");
        repository = new EvaluationRepositoryPostgres(jdbc);
    }

    @Test
    void sauvegarderPuisRelireRetrouveLaMemeEvaluation() {
        EvaluationQualite original = EvaluationQualite.creer(
                UUID.randomUUID(), "Perceuse XR", Map.of("marque", "Bosch"));
        original.ajouterVariant();
        original.ajouterVariant();

        repository.sauvegarder(original);
        EvaluationQualite relue = repository.trouverParModeleId(original.modeleId()).orElseThrow();

        assertEquals(original.modeleId(), relue.modeleId());
        assertEquals("Perceuse XR", relue.nom());
        assertEquals(Map.of("marque", "Bosch"), relue.attributs());
        assertEquals(2, relue.nombreDeVariants());
        assertTrue(relue.estConforme());
    }

    @Test
    void unIdentifiantInconnuRetourneUnResultatVide() {
        assertTrue(repository.trouverParModeleId(UUID.randomUUID()).isEmpty());
    }

    @Test
    void resauvegarderMetAJourLaLigneSansEnCreerUneSeconde() {
        EvaluationQualite evaluation = EvaluationQualite.creer(
                UUID.randomUUID(), "Perceuse XR", Map.of("marque", "Bosch"));
        repository.sauvegarder(evaluation);

        evaluation.ajouterVariant();
        repository.sauvegarder(evaluation);

        Integer lignes = jdbc.queryForObject("SELECT count(*) FROM evaluation", Integer.class);
        assertEquals(1, lignes);
        assertEquals(1,
                repository.trouverParModeleId(evaluation.modeleId()).orElseThrow().nombreDeVariants());
    }

    @Test
    void lesConstatsSontRecalculesApresRelecture() {
        EvaluationQualite evaluation = EvaluationQualite.creer(UUID.randomUUID(), "Perceuse XR", Map.of());
        repository.sauvegarder(evaluation);

        EvaluationQualite relue = repository.trouverParModeleId(evaluation.modeleId()).orElseThrow();

        List<String> codes = relue.constats().stream().map(Constat::code).toList();
        assertEquals(List.of("MARQUE_ABSENTE", "AUCUN_VARIANT"), codes);
    }
}