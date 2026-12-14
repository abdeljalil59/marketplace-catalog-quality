package io.github.abdeljalil59.catalogquality.catalog.application.port.out;

import io.github.abdeljalil59.catalogquality.catalog.application.query.ModeleDetail;
import io.github.abdeljalil59.catalogquality.catalog.application.query.ModeleResume;
import io.github.abdeljalil59.catalogquality.catalog.application.query.StatistiqueCategorie;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ModeleLectureRepository {

    List<ModeleResume> lister(String categorie, String vendeur, int page, int taille);

    Optional<ModeleDetail> trouverDetail(UUID id);

    List<StatistiqueCategorie> statistiquesParCategorie();
}