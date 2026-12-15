package io.github.abdeljalil59.catalogquality.notification.application.usecase;

import io.github.abdeljalil59.catalogquality.notification.application.port.out.AbonnementRepository;
import io.github.abdeljalil59.catalogquality.notification.domain.Abonnement;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

class AbonnementsEnMemoire implements AbonnementRepository {

    private final Map<String, Abonnement> parVendeur = new HashMap<>();

    void ajouter(Abonnement abonnement) {
        parVendeur.put(abonnement.vendeur(), abonnement);
    }

    void supprimer(String vendeur) {
        parVendeur.remove(vendeur);
    }

    @Override
    public Optional<Abonnement> trouverParVendeur(String vendeur) {
        return Optional.ofNullable(parVendeur.get(vendeur));
    }
}