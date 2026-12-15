package io.github.abdeljalil59.catalogquality.notification.application.port.out;

public interface EnvoiWebhook {

    ResultatEnvoi envoyer(String url, String corps, long horodatage, String signature);
}