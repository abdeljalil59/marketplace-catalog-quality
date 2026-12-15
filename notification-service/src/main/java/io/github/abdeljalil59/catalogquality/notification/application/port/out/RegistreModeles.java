package io.github.abdeljalil59.catalogquality.notification.application.port.out;

import java.util.Optional;

public interface RegistreModeles {

    void enregistrer(String modeleId, String vendeur);

    Optional<String> vendeurDe(String modeleId);
}