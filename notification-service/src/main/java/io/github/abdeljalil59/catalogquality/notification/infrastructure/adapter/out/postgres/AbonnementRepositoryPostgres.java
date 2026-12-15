package io.github.abdeljalil59.catalogquality.notification.infrastructure.adapter.out.postgres;

import io.github.abdeljalil59.catalogquality.notification.application.port.out.AbonnementRepository;
import io.github.abdeljalil59.catalogquality.notification.domain.Abonnement;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;

public class AbonnementRepositoryPostgres implements AbonnementRepository {

    private final JdbcTemplate jdbc;

    public AbonnementRepositoryPostgres(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void enregistrer(Abonnement abonnement) {
        jdbc.update("""
                INSERT INTO abonnement (vendeur, url, secret) VALUES (?, ?, ?)
                ON CONFLICT (vendeur) DO UPDATE SET url = EXCLUDED.url, secret = EXCLUDED.secret
                """,
                abonnement.vendeur(), abonnement.url(), abonnement.secret());
    }

    @Override
    public Optional<Abonnement> trouverParVendeur(String vendeur) {
        return jdbc.query(
                "SELECT vendeur, url, secret FROM abonnement WHERE vendeur = ?",
                (resultat, numero) -> new Abonnement(
                        resultat.getString("vendeur"),
                        resultat.getString("url"),
                        resultat.getString("secret")),
                vendeur).stream().findFirst();
    }
}