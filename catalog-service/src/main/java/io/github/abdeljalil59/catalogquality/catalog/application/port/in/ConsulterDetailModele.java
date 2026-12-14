package io.github.abdeljalil59.catalogquality.catalog.application.port.in;

import io.github.abdeljalil59.catalogquality.catalog.application.query.ModeleDetail;
import java.util.Optional;
import java.util.UUID;

public interface ConsulterDetailModele {

    Optional<ModeleDetail> consulter(UUID id);
}