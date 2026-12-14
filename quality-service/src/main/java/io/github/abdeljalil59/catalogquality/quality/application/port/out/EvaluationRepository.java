package io.github.abdeljalil59.catalogquality.quality.application.port.out;

import io.github.abdeljalil59.catalogquality.quality.domain.EvaluationQualite;
import java.util.Optional;
import java.util.UUID;

public interface EvaluationRepository {

    void sauvegarder(EvaluationQualite evaluation);

    Optional<EvaluationQualite> trouverParModeleId(UUID modeleId);
}