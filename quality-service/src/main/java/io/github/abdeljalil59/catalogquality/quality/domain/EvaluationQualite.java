package io.github.abdeljalil59.catalogquality.quality.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class EvaluationQualite {

    private static final int LONGUEUR_MINIMALE_DU_NOM = 5;

    private final UUID modeleId;
    private final String nom;
    private final Map<String, String> attributs;
    private int nombreDeVariants;
    private List<Constat> constats;

    private EvaluationQualite(UUID modeleId, String nom, Map<String, String> attributs) {
        this.modeleId = modeleId;
        this.nom = nom;
        this.attributs = attributs;
    }

    public static EvaluationQualite creer(UUID modeleId, String nom, Map<String, String> attributs) {
        return reconstituer(modeleId, nom, attributs, 0);
    }

    public static EvaluationQualite reconstituer(
            UUID modeleId, String nom, Map<String, String> attributs, int nombreDeVariants) {
        EvaluationQualite evaluation = new EvaluationQualite(modeleId, nom, Map.copyOf(attributs));
        evaluation.nombreDeVariants = nombreDeVariants;
        evaluation.evaluer();
        return evaluation;
    }

    public void ajouterVariant() {
        nombreDeVariants++;
        evaluer();
    }

    private void evaluer() {
        List<Constat> resultat = new ArrayList<>();
        if (nom == null || nom.strip().length() < LONGUEUR_MINIMALE_DU_NOM) {
            resultat.add(new Constat("NOM_TROP_COURT",
                    "Le nom doit contenir au moins " + LONGUEUR_MINIMALE_DU_NOM + " caractères"));
        }
        String marque = attributs.get("marque");
        if (marque == null || marque.isBlank()) {
            resultat.add(new Constat("MARQUE_ABSENTE", "L'attribut marque est absent ou vide"));
        }
        if (nombreDeVariants == 0) {
            resultat.add(new Constat("AUCUN_VARIANT", "Le modèle n'a aucun variant"));
        }
        this.constats = List.copyOf(resultat);
    }

    public UUID modeleId() {
        return modeleId;
    }

    public String nom() {
        return nom;
    }

    public Map<String, String> attributs() {
        return attributs;
    }

    public int nombreDeVariants() {
        return nombreDeVariants;
    }

    public List<Constat> constats() {
        return constats;
    }

    public boolean estConforme() {
        return constats.isEmpty();
    }
}