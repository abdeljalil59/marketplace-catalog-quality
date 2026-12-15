package io.github.abdeljalil59.catalogquality.notification.infrastructure.adapter.out.postgres;

import io.github.abdeljalil59.catalogquality.notification.application.port.out.RegistreModeles;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;

public class RegistreModelesPostgres implements RegistreModeles {

    private final JdbcTemplate jdbc;

    public RegistreModelesPostgres(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void enregistrer(String modeleId, String vendeur) {
        jdbc.update("""
                INSERT INTO modele_vendeur (modele_id, vendeur) VALUES (?, ?)
                ON CONFLICT (modele_id) DO UPDATE SET vendeur = EXCLUDED.vendeur
                """,
                modeleId, vendeur);
    }

    @Override
    public Optional<String> vendeurDe(String modeleId) {
        return jdbc.query(
                "SELECT vendeur FROM modele_vendeur WHERE modele_id = ?",
                (resultat, numero) -> resultat.getString("vendeur"),
                modeleId).stream().findFirst();
    }
}