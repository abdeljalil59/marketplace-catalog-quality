package io.github.abdeljalil59.catalogquality.notification.application.port.out;

import io.github.abdeljalil59.catalogquality.notification.domain.Abonnement;
import java.util.Optional;

public interface AbonnementRepository {

    Optional<Abonnement> trouverParVendeur(String vendeur);
}