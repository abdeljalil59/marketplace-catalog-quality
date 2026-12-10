package io.github.abdeljalil59.catalogquality.catalog.application.port.out;

import io.github.abdeljalil59.catalogquality.catalog.domain.Modele;
import java.util.Optional;
import java.util.UUID;

public interface ModeleRepository {

    void sauvegarder(Modele modele);

    Optional<Modele> trouverParId(UUID id);
}