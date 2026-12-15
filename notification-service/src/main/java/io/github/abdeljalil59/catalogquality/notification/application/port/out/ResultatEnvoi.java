package io.github.abdeljalil59.catalogquality.notification.application.port.out;

public record ResultatEnvoi(boolean reussi, String erreur) {

    public static ResultatEnvoi succes() {
        return new ResultatEnvoi(true, null);
    }

    public static ResultatEnvoi echec(String erreur) {
        return new ResultatEnvoi(false, erreur);
    }
}