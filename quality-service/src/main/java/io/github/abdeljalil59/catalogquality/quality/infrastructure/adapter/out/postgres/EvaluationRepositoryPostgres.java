package io.github.abdeljalil59.catalogquality.quality.infrastructure.adapter.out.postgres;

import io.github.abdeljalil59.catalogquality.quality.application.port.out.EvaluationRepository;
import io.github.abdeljalil59.catalogquality.quality.domain.EvaluationQualite;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import tools.jackson.databind.json.JsonMapper;

public class EvaluationRepositoryPostgres implements EvaluationRepository {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final JdbcTemplate jdbc;

    public EvaluationRepositoryPostgres(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void sauvegarder(EvaluationQualite evaluation) {
        jdbc.update("""
                INSERT INTO evaluation (modele_id, nom, attributs, nombre_de_variants)
                VALUES (?, ?, CAST(? AS jsonb), ?)
                ON CONFLICT (modele_id) DO UPDATE SET
                    nom = EXCLUDED.nom,
                    attributs = EXCLUDED.attributs,
                    nombre_de_variants = EXCLUDED.nombre_de_variants
                """,
                evaluation.modeleId(),
                evaluation.nom(),
                JSON.writeValueAsString(evaluation.attributs()),
                evaluation.nombreDeVariants());
    }

    @Override
    public Optional<EvaluationQualite> trouverParModeleId(UUID modeleId) {
        return jdbc.query(
                "SELECT modele_id, nom, attributs, nombre_de_variants FROM evaluation WHERE modele_id = ?",
                (rs, ligne) -> EvaluationQualite.reconstituer(
                        rs.getObject("modele_id", UUID.class),
                        rs.getString("nom"),
                        lireAttributs(rs.getString("attributs")),
                        rs.getInt("nombre_de_variants")),
                modeleId).stream().findFirst();
    }

    @SuppressWarnings("unchecked")
    private static Map<String, String> lireAttributs(String json) {
        return JSON.readValue(json, Map.class);
    }
}