package io.github.abdeljalil59.catalogquality.notification.infrastructure.adapter.out.http;

import io.github.abdeljalil59.catalogquality.notification.application.port.out.EnvoiWebhook;
import io.github.abdeljalil59.catalogquality.notification.application.port.out.ResultatEnvoi;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class EnvoiWebhookHttp implements EnvoiWebhook {

    private final HttpClient client;
    private final Duration delaiMaximal;

    public EnvoiWebhookHttp(Duration delaiMaximal) {
        this.delaiMaximal = delaiMaximal;
        this.client = HttpClient.newBuilder()
                .connectTimeout(delaiMaximal)
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
    }

    @Override
    public ResultatEnvoi envoyer(String url, String corps, long horodatage, String signature) {
        try {
            HttpRequest requete = HttpRequest.newBuilder(URI.create(url))
                    .timeout(delaiMaximal)
                    .header("Content-Type", "application/json")
                    .header("X-Webhook-Timestamp", String.valueOf(horodatage))
                    .header("X-Webhook-Signature", signature)
                    .POST(HttpRequest.BodyPublishers.ofString(corps))
                    .build();
            HttpResponse<Void> reponse = client.send(requete, HttpResponse.BodyHandlers.discarding());
            int code = reponse.statusCode();
            return code >= 200 && code < 300
                    ? ResultatEnvoi.succes()
                    : ResultatEnvoi.echec("HTTP " + code);
        } catch (IllegalArgumentException e) {
            return ResultatEnvoi.echec("URL invalide : " + url);
        } catch (IOException e) {
            return ResultatEnvoi.echec("Erreur réseau : " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return ResultatEnvoi.echec("Envoi interrompu");
        }
    }
}