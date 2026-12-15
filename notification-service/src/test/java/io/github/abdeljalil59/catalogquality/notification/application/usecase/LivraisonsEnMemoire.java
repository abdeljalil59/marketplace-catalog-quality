package io.github.abdeljalil59.catalogquality.notification.application.usecase;

import io.github.abdeljalil59.catalogquality.notification.application.port.out.LivraisonRepository;
import io.github.abdeljalil59.catalogquality.notification.domain.Livraison;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

class LivraisonsEnMemoire implements LivraisonRepository {

    private final List<Livraison> livraisons = new ArrayList<>();

    List<Livraison> toutes() {
        return List.copyOf(livraisons);
    }

    @Override
    public boolean existe(String evenementId, String vendeur) {
        return livraisons.stream().anyMatch(
                l -> l.evenementId().equals(evenementId) && l.vendeur().equals(vendeur));
    }

    @Override
    public void sauvegarder(Livraison livraison) {
        livraisons.removeIf(l -> l.id().equals(livraison.id()));
        livraisons.add(livraison);
    }

    @Override
    public List<Livraison> trouverDues(Instant maintenant, int limite) {
        return livraisons.stream().filter(l -> l.estDue(maintenant)).limit(limite).toList();
    }
}