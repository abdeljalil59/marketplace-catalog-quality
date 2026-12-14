package io.github.abdeljalil59.catalogquality.quality.infrastructure.adapter.out.postgres;

import io.github.abdeljalil59.catalogquality.quality.application.port.out.EvenementsTraites;
import org.springframework.jdbc.core.JdbcTemplate;

public class EvenementsTraitesPostgres implements EvenementsTraites {

    private final JdbcTemplate jdbc;

    public EvenementsTraitesPostgres(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public boolean dejaTraite(String eventId) {
        Boolean existe = jdbc.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM evenement_traite WHERE event_id = ?)",
                Boolean.class, eventId);
        return Boolean.TRUE.equals(existe);
    }

    @Override
    public void marquerTraite(String eventId) {
        jdbc.update(
                "INSERT INTO evenement_traite (event_id) VALUES (?) ON CONFLICT (event_id) DO NOTHING",
                eventId);
    }
}