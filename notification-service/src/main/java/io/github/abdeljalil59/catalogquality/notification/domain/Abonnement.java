package io.github.abdeljalil59.catalogquality.notification.domain;

public record Abonnement(String vendeur, String url, String secret) {

    public Abonnement {
        exiger(vendeur, "Le vendeur est obligatoire");
        exiger(url, "L'URL est obligatoire");
        exiger(secret, "Le secret est obligatoire");
    }

    private static void exiger(String valeur, String message) {
        if (valeur == null || valeur.isBlank()) {
            throw new IllegalArgumentException(message);
        }
    }

    @Override
    public String toString() {
        return "Abonnement[vendeur=" + vendeur + ", url=" + url + ", secret=***]";
    }
}