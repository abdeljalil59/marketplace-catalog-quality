package io.github.abdeljalil59.catalogquality.notification.application.port.out;

import io.github.abdeljalil59.catalogquality.notification.domain.Livraison;
import java.time.Instant;
import java.util.List;

public interface LivraisonRepository {

    boolean existe(String evenementId, String vendeur);

    void sauvegarder(Livraison livraison);

    List<Livraison> trouverDues(Instant maintenant, int limite);
}