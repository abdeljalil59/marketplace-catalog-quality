package io.github.abdeljalil59.catalogquality.notification.infrastructure.adapter.out.postgres;

import io.github.abdeljalil59.catalogquality.notification.application.port.out.LivraisonRepository;
import io.github.abdeljalil59.catalogquality.notification.domain.Livraison;
import io.github.abdeljalil59.catalogquality.notification.domain.StatutLivraison;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;

public class LivraisonRepositoryPostgres implements LivraisonRepository {

    private static final String COLONNES =
            "id, evenement_id, vendeur, url, corps, statut, tentatives, prochaine_tentative, derniere_erreur";

    private final JdbcTemplate jdbc;

    public LivraisonRepositoryPostgres(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public boolean existe(String evenementId, String vendeur) {
        Boolean existe = jdbc.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM livraison WHERE evenement_id = ? AND vendeur = ?)",
                Boolean.class, evenementId, vendeur);
        return Boolean.TRUE.equals(existe);
    }

    @Override
    public void sauvegarder(Livraison livraison) {
        jdbc.update("INSERT INTO livraison (" + COLONNES + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) "
                        + "ON CONFLICT (id) DO UPDATE SET statut = EXCLUDED.statut, "
                        + "tentatives = EXCLUDED.tentatives, "
                        + "prochaine_tentative = EXCLUDED.prochaine_tentative, "
                        + "derniere_erreur = EXCLUDED.derniere_erreur",
                livraison.id(), livraison.evenementId(), livraison.vendeur(), livraison.url(),
                livraison.corps(), livraison.statut().name(), livraison.tentatives(),
                enDate(livraison.prochaineTentative()), livraison.derniereErreur());
    }

    @Override
    public List<Livraison> trouverDues(Instant maintenant, int limite) {
        return jdbc.query(
                "SELECT " + COLONNES + " FROM livraison "
                        + "WHERE statut = 'EN_ATTENTE' AND prochaine_tentative <= ? "
                        + "ORDER BY prochaine_tentative, id LIMIT ?",
                LivraisonRepositoryPostgres::versLivraison,
                enDate(maintenant), limite);
    }

    private static OffsetDateTime enDate(Instant instant) {
        return OffsetDateTime.ofInstant(instant, ZoneOffset.UTC);
    }

    private static Livraison versLivraison(ResultSet resultat, int numero) throws SQLException {
        return Livraison.reconstituer(
                resultat.getObject("id", UUID.class),
                resultat.getString("evenement_id"),
                resultat.getString("vendeur"),
                resultat.getString("url"),
                resultat.getString("corps"),
                StatutLivraison.valueOf(resultat.getString("statut")),
                resultat.getInt("tentatives"),
                resultat.getObject("prochaine_tentative", OffsetDateTime.class).toInstant(),
                resultat.getString("derniere_erreur"));
    }
}