package io.github.abdeljalil59.catalogquality.catalog.application.usecase;

import io.github.abdeljalil59.catalogquality.catalog.application.port.out.ModeleRepository;
import io.github.abdeljalil59.catalogquality.catalog.domain.Modele;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

class ModeleRepositoryEnMemoire implements ModeleRepository {

    private final Map<UUID, Modele> modeles = new HashMap<>();
    private int nombreDeSauvegardes = 0;

    @Override
    public void sauvegarder(Modele modele) {
        modeles.put(modele.id(), modele);
        nombreDeSauvegardes++;
    }

    @Override
    public Optional<Modele> trouverParId(UUID id) {
        return Optional.ofNullable(modeles.get(id));
    }

    int nombreDeSauvegardes() {
        return nombreDeSauvegardes;
    }
}