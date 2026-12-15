package io.github.abdeljalil59.catalogquality.notification.application.usecase;

import io.github.abdeljalil59.catalogquality.notification.application.port.out.EnvoiWebhook;
import io.github.abdeljalil59.catalogquality.notification.application.port.out.ResultatEnvoi;
import java.util.ArrayList;
import java.util.List;

class EnvoiEspion implements EnvoiWebhook {

    record Appel(String url, String corps, long horodatage, String signature) {
    }

    final List<Appel> appels = new ArrayList<>();
    ResultatEnvoi reponse = ResultatEnvoi.succes();
    String urlQuiLeveUneException;

    @Override
    public ResultatEnvoi envoyer(String url, String corps, long horodatage, String signature) {
        appels.add(new Appel(url, corps, horodatage, signature));
        if (url.equals(urlQuiLeveUneException)) {
            throw new IllegalStateException("panne");
        }
        return reponse;
    }
}