package io.github.abdeljalil59.catalogquality.catalog.infrastructure.adapter.out.memory;

import io.github.abdeljalil59.catalogquality.catalog.application.port.out.ModeleRepository;
import io.github.abdeljalil59.catalogquality.catalog.domain.Modele;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

@Component
public class ModeleRepositoryMemoire implements ModeleRepository {

    private final Map<UUID, Modele> modeles = new ConcurrentHashMap<>();

    @Override
    public void sauvegarder(Modele modele) {
        modeles.put(modele.id(), modele);
    }

    @Override
    public Optional<Modele> trouverParId(UUID id) {
        return Optional.ofNullable(modeles.get(id));
    }
}