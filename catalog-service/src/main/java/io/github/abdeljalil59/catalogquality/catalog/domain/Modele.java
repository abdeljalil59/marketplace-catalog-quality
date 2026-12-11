package io.github.abdeljalil59.catalogquality.catalog.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class Modele {

    private final UUID id;
    private final String nom;
    private final String categorie;
    private final Map<String, String> attributs;
    private final String vendeur;
    private final Set<String> axes;
    private final List<Variant> variants = new ArrayList<>();
    private final List<EvenementDomaine> evenements = new ArrayList<>();

    private Modele(UUID id, String nom, String categorie, Map<String, String> attributs,
                   String vendeur, Set<String> axes) {
        this.id = id;
        this.nom = nom;
        this.categorie = categorie;
        this.attributs = attributs;
        this.vendeur = vendeur;
        this.axes = axes;
    }

    public static Modele soumettre(String nom, String categorie, Map<String, String> attributs,
                                   String vendeur, List<String> axes) {
        if (nom == null || nom.isBlank()) {
            throw new InvariantViole("Le nom du modèle ne doit pas être vide");
        }
        Modele modele = new Modele(UUID.randomUUID(), nom, categorie,
                Map.copyOf(attributs), vendeur, Set.copyOf(axes));
        modele.evenements.add(new ModeleSoumis(
                modele.id, nom, categorie, vendeur, modele.attributs, modele.axes));
        return modele;
    }

    public static Modele reconstituer(UUID id, String nom, String categorie,
                                      Map<String, String> attributs, String vendeur,
                                      List<String> axes, List<Variant> variants) {
        Modele modele = new Modele(id, nom, categorie,
                Map.copyOf(attributs), vendeur, Set.copyOf(axes));
        modele.variants.addAll(variants);
        return modele;
    }

    public void ajouterVariant(Map<String, String> valeursParAxe) {
        if (!valeursParAxe.keySet().equals(axes)) {
            throw new InvariantViole("Le variant doit avoir une valeur pour chaque axe : " + axes);
        }
        Variant variant = new Variant(valeursParAxe);
        if (variants.contains(variant)) {
            throw new InvariantViole("Ce variant existe déjà");
        }
        variants.add(variant);
        evenements.add(new VariantAjoute(id, variant.valeursParAxe()));
    }

    public UUID id() {
        return id;
    }

    public String nom() {
        return nom;
    }

    public String categorie() {
        return categorie;
    }

    public Map<String, String> attributs() {
        return attributs;
    }

    public String vendeur() {
        return vendeur;
    }

    public Set<String> axes() {
        return axes;
    }

    public List<Variant> variants() {
        return List.copyOf(variants);
    }

    public List<EvenementDomaine> evenementsProduits() {
        return List.copyOf(evenements);
    }
}