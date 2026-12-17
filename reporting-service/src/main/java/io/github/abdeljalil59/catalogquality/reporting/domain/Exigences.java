package io.github.abdeljalil59.catalogquality.reporting.domain;

final class Exigences {

    private Exigences() {
    }

    static String texte(String valeur, String nom) {
        if (valeur == null || valeur.isBlank()) {
            throw new IllegalArgumentException(nom + " est obligatoire");
        }
        return valeur;
    }

    static <T> T present(T valeur, String nom) {
        if (valeur == null) {
            throw new IllegalArgumentException(nom + " est obligatoire");
        }
        return valeur;
    }
}