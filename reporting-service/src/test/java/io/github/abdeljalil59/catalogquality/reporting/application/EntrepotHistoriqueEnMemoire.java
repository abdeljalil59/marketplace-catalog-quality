package io.github.abdeljalil59.catalogquality.reporting.application;

import io.github.abdeljalil59.catalogquality.reporting.application.port.out.EntrepotHistorique;
import io.github.abdeljalil59.catalogquality.reporting.domain.EvenementCatalogue;
import io.github.abdeljalil59.catalogquality.reporting.domain.EvenementCatalogue.ModeleSoumis;
import io.github.abdeljalil59.catalogquality.reporting.domain.EvenementCatalogue.VariantAjoute;
import io.github.abdeljalil59.catalogquality.reporting.domain.StatistiquesCatalogue;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

class EntrepotHistoriqueEnMemoire implements EntrepotHistorique {

    private final Map<String, EvenementCatalogue> lignes = new LinkedHashMap<>();

    @Override
    public boolean contient(String evenementId) {
        return lignes.containsKey(evenementId);
    }

    @Override
    public void ajouter(EvenementCatalogue evenement) {
        lignes.put(evenement.evenementId(), evenement);
    }

    @Override
    public StatistiquesCatalogue statistiques() {
        Map<String, Long> parCategorie = new HashMap<>();
        Map<String, Long> parVendeur = new HashMap<>();
        long variants = 0;
        for (EvenementCatalogue evenement : lignes.values()) {
            switch (evenement) {
                case ModeleSoumis modele -> {
                    parCategorie.merge(modele.categorie(), 1L, Long::sum);
                    parVendeur.merge(modele.vendeur(), 1L, Long::sum);
                }
                case VariantAjoute variant -> variants++;
            }
        }
        return new StatistiquesCatalogue(parCategorie, parVendeur, variants);
    }

    int nombreDeLignes() {
        return lignes.size();
    }
}