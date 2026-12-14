package io.github.abdeljalil59.catalogquality.quality.infrastructure.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.abdeljalil59.catalogquality.quality.application.port.in.ModeleSoumisRecu;
import io.github.abdeljalil59.catalogquality.quality.application.port.in.TraiterEvenementCatalogue;
import io.github.abdeljalil59.catalogquality.quality.application.port.in.VariantAjouteRecu;
import io.github.abdeljalil59.catalogquality.quality.application.port.out.EvenementsTraites;
import io.github.abdeljalil59.catalogquality.quality.application.usecase.TraiterEvenementCatalogueHandler;
import io.github.abdeljalil59.catalogquality.quality.infrastructure.adapter.out.postgres.EvaluationRepositoryPostgres;
import io.github.abdeljalil59.catalogquality.quality.infrastructure.adapter.out.postgres.EvenementsTraitesPostgres;
import java.util.Map;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
class TraiterEvenementCatalogueTransactionnelTest {

    @Container
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    private DataSourceTransactionManager transactionManager;
    private EvaluationRepositoryPostgres evaluations;
    private EvenementsTraitesPostgres traites;
    private TraiterEvenementCatalogue traitementNormal;
    private UUID modeleId;

    @BeforeEach
    void preparer() {
        DataSource dataSource = new DriverManagerDataSource(
                postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
        Flyway.configure().dataSource(dataSource).load().migrate();
        JdbcTemplate jdbc = new JdbcTemplate(dataSource);
        jdbc.update("DELETE FROM evaluation");
        jdbc.update("DELETE FROM evenement_traite");

        transactionManager = new DataSourceTransactionManager(dataSource);
        evaluations = new EvaluationRepositoryPostgres(jdbc);
        traites = new EvenementsTraitesPostgres(jdbc);
        traitementNormal = new TraiterEvenementCatalogueTransactionnel(
                new TraiterEvenementCatalogueHandler(evaluations, traites), transactionManager);
        modeleId = UUID.randomUUID();
        traitementNormal.traiter(
                new ModeleSoumisRecu("evt-1", modeleId, "Perceuse XR", Map.of("marque", "Bosch")));
    }

    private TraiterEvenementCatalogue traitementEnPanneAvantLeMarquage() {
        EvenementsTraites enPanne = new EvenementsTraites() {
            @Override
            public boolean dejaTraite(String eventId) {
                return traites.dejaTraite(eventId);
            }

            @Override
            public void marquerTraite(String eventId) {
                throw new IllegalStateException("panne entre la sauvegarde et le marquage");
            }
        };
        return new TraiterEvenementCatalogueTransactionnel(
                new TraiterEvenementCatalogueHandler(evaluations, enPanne), transactionManager);
    }

    @Test
    void unTraitementReussiEnregistreLEvaluationEtMarqueLEvenement() {
        traitementNormal.traiter(new VariantAjouteRecu("evt-2", modeleId));

        assertEquals(1, evaluations.trouverParModeleId(modeleId).orElseThrow().nombreDeVariants());
        assertTrue(traites.dejaTraite("evt-2"));
    }

    @Test
    void uneErreurApresLaSauvegardeAnnuleLaSauvegarde() {
        TraiterEvenementCatalogue enPanne = traitementEnPanneAvantLeMarquage();

        assertThrows(IllegalStateException.class,
                () -> enPanne.traiter(new VariantAjouteRecu("evt-2", modeleId)));

        assertEquals(0, evaluations.trouverParModeleId(modeleId).orElseThrow().nombreDeVariants());
        assertFalse(traites.dejaTraite("evt-2"));
    }

    @Test
    void apresUnePanneLeMemeEvenementEstTraiteUneSeuleFois() {
        TraiterEvenementCatalogue enPanne = traitementEnPanneAvantLeMarquage();
        VariantAjouteRecu variant = new VariantAjouteRecu("evt-2", modeleId);
        assertThrows(IllegalStateException.class, () -> enPanne.traiter(variant));

        traitementNormal.traiter(variant);
        traitementNormal.traiter(variant);

        assertEquals(1, evaluations.trouverParModeleId(modeleId).orElseThrow().nombreDeVariants());
    }
}