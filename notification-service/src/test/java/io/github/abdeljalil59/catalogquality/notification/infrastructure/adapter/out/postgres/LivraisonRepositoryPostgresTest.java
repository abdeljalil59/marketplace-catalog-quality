package io.github.abdeljalil59.catalogquality.notification.infrastructure.adapter.out.postgres;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.abdeljalil59.catalogquality.notification.domain.Livraison;
import io.github.abdeljalil59.catalogquality.notification.domain.StatutLivraison;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
class LivraisonRepositoryPostgresTest {

    private static final Instant T0 = Instant.parse("2026-12-15T10:00:00Z");

    @Container
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    private LivraisonRepositoryPostgres repository;

    @BeforeEach
    void preparer() {
        DriverManagerDataSource source = new DriverManagerDataSource(
                postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
        Flyway.configure().dataSource(source).load().migrate();
        JdbcTemplate jdbc = new JdbcTemplate(source);
        jdbc.execute("TRUNCATE livraison");
        repository = new LivraisonRepositoryPostgres(jdbc);
    }

    private static Livraison nouvelle(String evenementId, String vendeur, Instant instant) {
        return Livraison.planifier(evenementId, vendeur,
                "https://" + vendeur + ".example/webhook", "{\"id\":\"" + evenementId + "\"}", instant);
    }

    @Test
    void uneLivraisonSauvegardeeEstRelueAvecTousSesChamps() {
        Livraison livraison = nouvelle("evt-1", "vendeur-1", T0);
        repository.sauvegarder(livraison);

        List<Livraison> dues = repository.trouverDues(T0, 10);

        assertEquals(1, dues.size());
        Livraison relue = dues.get(0);
        assertEquals(livraison.id(), relue.id());
        assertEquals("evt-1", relue.evenementId());
        assertEquals("vendeur-1", relue.vendeur());
        assertEquals("https://vendeur-1.example/webhook", relue.url());
        assertEquals("{\"id\":\"evt-1\"}", relue.corps());
        assertEquals(StatutLivraison.EN_ATTENTE, relue.statut());
        assertEquals(0, relue.tentatives());
        assertEquals(T0, relue.prochaineTentative());
        assertNull(relue.derniereErreur());
    }

    @Test
    void existeSeBaseSurLeCoupleEvenementEtVendeur() {
        repository.sauvegarder(nouvelle("evt-1", "vendeur-1", T0));

        assertTrue(repository.existe("evt-1", "vendeur-1"));
        assertFalse(repository.existe("evt-1", "vendeur-2"));
        assertFalse(repository.existe("evt-2", "vendeur-1"));
    }

    @Test
    void sauvegarderUneLivraisonExistanteLaMetAJourSansLaDupliquer() {
        Livraison livraison = nouvelle("evt-1", "vendeur-1", T0);
        repository.sauvegarder(livraison);
        livraison.marquerEnEchec("HTTP 503", T0);
        repository.sauvegarder(livraison);

        List<Livraison> dues = repository.trouverDues(T0.plus(Duration.ofMinutes(1)), 10);

        assertEquals(1, dues.size());
        assertEquals(1, dues.get(0).tentatives());
        assertEquals("HTTP 503", dues.get(0).derniereErreur());
        assertEquals(T0.plus(Duration.ofMinutes(1)), dues.get(0).prochaineTentative());
        assertTrue(repository.trouverDues(T0, 10).isEmpty());
    }

    @Test
    void trouverDuesIgnoreLesTermineesEtLesFuturesEtRespecteLOrdreEtLaLimite() {
        Livraison tardive = nouvelle("evt-1", "vendeur-1", T0.plusSeconds(20));
        Livraison ancienne = nouvelle("evt-2", "vendeur-1", T0);
        Livraison milieu = nouvelle("evt-3", "vendeur-1", T0.plusSeconds(10));
        Livraison livree = nouvelle("evt-4", "vendeur-1", T0);
        livree.marquerLivree();
        Livraison abandonnee = nouvelle("evt-5", "vendeur-1", T0);
        for (int i = 0; i < 5; i++) {
            abandonnee.marquerEnEchec("x", T0);
        }
        Livraison future = nouvelle("evt-6", "vendeur-1", T0.plus(Duration.ofHours(1)));
        List.of(tardive, ancienne, milieu, livree, abandonnee, future).forEach(repository::sauvegarder);

        List<String> evenements = repository.trouverDues(T0.plusSeconds(30), 2).stream()
                .map(Livraison::evenementId).toList();

        assertEquals(List.of("evt-2", "evt-3"), evenements);
    }

    @Test
    void deuxLivraisonsPourLeMemeEvenementEtLeMemeVendeurSontRefusees() {
        repository.sauvegarder(nouvelle("evt-1", "vendeur-1", T0));

        assertThrows(DataIntegrityViolationException.class,
                () -> repository.sauvegarder(nouvelle("evt-1", "vendeur-1", T0)));
    }
}