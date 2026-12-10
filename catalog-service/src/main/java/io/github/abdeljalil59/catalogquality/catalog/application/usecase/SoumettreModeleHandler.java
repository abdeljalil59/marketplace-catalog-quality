package io.github.abdeljalil59.catalogquality.catalog.application.usecase;

import io.github.abdeljalil59.catalogquality.catalog.application.port.in.SoumettreModele;
import io.github.abdeljalil59.catalogquality.catalog.application.port.in.SoumettreModeleCommande;
import io.github.abdeljalil59.catalogquality.catalog.application.port.out.ModeleRepository;
import io.github.abdeljalil59.catalogquality.catalog.domain.Modele;
import java.util.UUID;

public class SoumettreModeleHandler implements SoumettreModele {

    private final ModeleRepository repository;

    public SoumettreModeleHandler(ModeleRepository repository) {
        this.repository = repository;
    }

    @Override
    public UUID executer(SoumettreModeleCommande commande) {
        Modele modele = Modele.soumettre(
                commande.nom(),
                commande.categorie(),
                commande.attributs(),
                commande.vendeur(),
                commande.axes());
        repository.sauvegarder(modele);
        return modele.id();
    }
}