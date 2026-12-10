package io.github.abdeljalil59.catalogquality.catalog.application.usecase;

import io.github.abdeljalil59.catalogquality.catalog.application.ModeleIntrouvable;
import io.github.abdeljalil59.catalogquality.catalog.application.port.in.AjouterVariant;
import io.github.abdeljalil59.catalogquality.catalog.application.port.in.AjouterVariantCommande;
import io.github.abdeljalil59.catalogquality.catalog.application.port.out.ModeleRepository;
import io.github.abdeljalil59.catalogquality.catalog.domain.Modele;

public class AjouterVariantHandler implements AjouterVariant {

    private final ModeleRepository repository;

    public AjouterVariantHandler(ModeleRepository repository) {
        this.repository = repository;
    }

    @Override
    public void executer(AjouterVariantCommande commande) {
        Modele modele = repository.trouverParId(commande.modeleId())
                .orElseThrow(() -> new ModeleIntrouvable(commande.modeleId()));
        modele.ajouterVariant(commande.valeursParAxe());
        repository.sauvegarder(modele);
    }
}