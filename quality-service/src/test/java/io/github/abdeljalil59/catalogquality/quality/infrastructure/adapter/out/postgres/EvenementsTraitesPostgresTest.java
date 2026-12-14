package io.github.abdeljalil59.catalogquality.quality.infrastructure.adapter.out.postgres;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
class EvenementsTraitesPostgresTest {

    @Container
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    private EvenementsTraitesPostgres evenementsTraites;

    @BeforeEach
    void preparer() {
        DataSource dataSource = new DriverManagerDataSource(
                postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
        Flyway.configure().dataSource(dataSource).load().migrate();
        JdbcTemplate jdbc = new JdbcTemplate(dataSource);
        jdbc.update("DELETE FROM evenement_traite");
        evenementsTraites = new EvenementsTraitesPostgres(jdbc);
    }

    @Test
    void unEvenementJamaisMarqueNEstPasTraite() {
        assertFalse(evenementsTraites.dejaTraite("evt-1"));
    }

    @Test
    void unEvenementMarqueEstTraiteMaisPasLesAutres() {
        evenementsTraites.marquerTraite("evt-1");

        assertTrue(evenementsTraites.dejaTraite("evt-1"));
        assertFalse(evenementsTraites.dejaTraite("evt-2"));
    }

    @Test
    void marquerDeuxFoisLeMemeEvenementNeLevePasDErreur() {
        evenementsTraites.marquerTraite("evt-1");

        assertDoesNotThrow(() -> evenementsTraites.marquerTraite("evt-1"));
    }
}