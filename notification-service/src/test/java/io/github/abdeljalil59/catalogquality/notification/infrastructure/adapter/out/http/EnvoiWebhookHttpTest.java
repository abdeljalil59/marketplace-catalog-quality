package io.github.abdeljalil59.catalogquality.notification.infrastructure.adapter.out.http;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import io.github.abdeljalil59.catalogquality.notification.application.port.out.ResultatEnvoi;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class EnvoiWebhookHttpTest {

    private static HttpServer demarrer(String chemin, HttpHandler handler) throws IOException {
        HttpServer serveur = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        serveur.createContext(chemin, handler);
        serveur.start();
        return serveur;
    }

    private static String urlDe(HttpServer serveur, String chemin) {
        return "http://127.0.0.1:" + serveur.getAddress().getPort() + chemin;
    }

    private static void repondre(HttpExchange echange, int code) throws IOException {
        echange.sendResponseHeaders(code, -1);
        echange.close();
    }

    private final EnvoiWebhookHttp envoi = new EnvoiWebhookHttp(Duration.ofSeconds(2));

    @Test
    void envoieUnPostJsonAvecLaSignatureEtLHorodatage() throws Exception {
        AtomicReference<String> methode = new AtomicReference<>();
        AtomicReference<String> corpsRecu = new AtomicReference<>();
        AtomicReference<String> signatureRecue = new AtomicReference<>();
        AtomicReference<String> horodatageRecu = new AtomicReference<>();
        AtomicReference<String> typeRecu = new AtomicReference<>();
        HttpServer serveur = demarrer("/webhook", echange -> {
            methode.set(echange.getRequestMethod());
            corpsRecu.set(new String(echange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            signatureRecue.set(echange.getRequestHeaders().getFirst("X-Webhook-Signature"));
            horodatageRecu.set(echange.getRequestHeaders().getFirst("X-Webhook-Timestamp"));
            typeRecu.set(echange.getRequestHeaders().getFirst("Content-Type"));
            repondre(echange, 200);
        });
        try {
            ResultatEnvoi resultat = envoi.envoyer(urlDe(serveur, "/webhook"), "{\"a\":1}", 1700000000L, "sha256=abc");

            assertTrue(resultat.reussi());
            assertEquals("POST", methode.get());
            assertEquals("{\"a\":1}", corpsRecu.get());
            assertEquals("sha256=abc", signatureRecue.get());
            assertEquals("1700000000", horodatageRecu.get());
            assertEquals("application/json", typeRecu.get());
        } finally {
            serveur.stop(0);
        }
    }

    @Test
    void uneReponseEnErreurEstUnEchecAvecLeCodeHttp() throws Exception {
        HttpServer serveur = demarrer("/webhook", echange -> repondre(echange, 500));
        try {
            ResultatEnvoi resultat = envoi.envoyer(urlDe(serveur, "/webhook"), "{}", 1L, "sha256=abc");

            assertFalse(resultat.reussi());
            assertEquals("HTTP 500", resultat.erreur());
        } finally {
            serveur.stop(0);
        }
    }

    @Test
    void uneRedirectionNEstPasSuivieEtCompteCommeUnEchec() throws Exception {
        AtomicInteger appelsAilleurs = new AtomicInteger();
        HttpServer serveur = demarrer("/", echange -> {
            if (echange.getRequestURI().getPath().equals("/ailleurs")) {
                appelsAilleurs.incrementAndGet();
                repondre(echange, 200);
            } else {
                echange.getResponseHeaders().add("Location", "/ailleurs");
                repondre(echange, 302);
            }
        });
        try {
            ResultatEnvoi resultat = envoi.envoyer(urlDe(serveur, "/webhook"), "{}", 1L, "sha256=abc");

            assertFalse(resultat.reussi());
            assertEquals("HTTP 302", resultat.erreur());
            assertEquals(0, appelsAilleurs.get());
        } finally {
            serveur.stop(0);
        }
    }

    @Test
    void unServeurInjoignableEstUnEchecReseau() throws Exception {
        HttpServer serveur = demarrer("/webhook", echange -> repondre(echange, 200));
        String url = urlDe(serveur, "/webhook");
        serveur.stop(0);

        ResultatEnvoi resultat = envoi.envoyer(url, "{}", 1L, "sha256=abc");

        assertFalse(resultat.reussi());
        assertTrue(resultat.erreur().startsWith("Erreur réseau"));
    }

    @Test
    void uneReponseTropLenteEstUnEchecReseau() throws Exception {
        HttpServer serveur = demarrer("/webhook", echange -> {
            try {
                Thread.sleep(1500);
                repondre(echange, 200);
            } catch (InterruptedException | IOException e) {
                echange.close();
            }
        });
        try {
            EnvoiWebhookHttp impatient = new EnvoiWebhookHttp(Duration.ofMillis(300));

            ResultatEnvoi resultat = impatient.envoyer(urlDe(serveur, "/webhook"), "{}", 1L, "sha256=abc");

            assertFalse(resultat.reussi());
            assertTrue(resultat.erreur().startsWith("Erreur réseau"));
        } finally {
            serveur.stop(0);
        }
    }

    @Test
    void uneUrlInvalideEstUnEchecSansException() {
        ResultatEnvoi resultat = envoi.envoyer("pas une url", "{}", 1L, "sha256=abc");

        assertFalse(resultat.reussi());
        assertTrue(resultat.erreur().startsWith("URL invalide"));
    }
}