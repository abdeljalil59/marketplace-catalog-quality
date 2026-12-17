package io.github.abdeljalil59.catalogquality.reporting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.testcontainers.gcloud.BigQueryEmulatorContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;

@Testcontainers
class SanteApplicationTest {

    @Container
    static final KafkaContainer KAFKA = new KafkaContainer("apache/kafka:4.0.0");

    @Container
    static final BigQueryEmulatorContainer EMULATEUR =
            new BigQueryEmulatorContainer("ghcr.io/goccy/bigquery-emulator:0.6.5");

    private static ConfigurableApplicationContext application;
    private static int port;

    @BeforeAll
    static void demarrer() {
        String suffixe = UUID.randomUUID().toString().substring(0, 8);
        application = SpringApplication.run(ReportingApplication.class,
                "--server.port=0",
                "--reporting.kafka.bootstrap-servers=" + KAFKA.getBootstrapServers(),
                "--reporting.kafka.topic=catalog.modeles.v1." + suffixe,
                "--reporting.kafka.group-id=sante-" + suffixe,
                "--reporting.bigquery.project=" + EMULATEUR.getProjectId(),
                "--reporting.bigquery.endpoint=" + EMULATEUR.getEmulatorHttpEndpoint(),
                "--reporting.bigquery.table=evenements_" + suffixe);
        port = Integer.parseInt(application.getEnvironment().getProperty("local.server.port"));
    }

    @AfterAll
    static void arreter() {
        if (application != null) {
            application.close();
        }
    }

    private static HttpResponse<String> appeler(String chemin) throws Exception {
        HttpRequest requete = HttpRequest.newBuilder(URI.create("http://localhost:" + port + chemin)).GET().build();
        return HttpClient.newHttpClient().send(requete, HttpResponse.BodyHandlers.ofString());
    }
    @Test
    void lEtatDeSanteEstUpAvecBigQueryKafkaEtLaDlt() throws Exception {
        HttpResponse<String> reponse = appeler("/actuator/health");

        assertEquals(200, reponse.statusCode(), reponse.body());
        assertTrue(reponse.body().endsWith("\"status\":\"UP\"}"), reponse.body());
        assertTrue(reponse.body().contains(
                "\"bigQuery\":{\"details\":{\"dataset\":\"reporting\"},\"status\":\"UP\"}"), reponse.body());
        assertTrue(reponse.body().contains(
                "\"kafka\":{\"details\":{\"noeuds\":1},\"status\":\"UP\"}"), reponse.body());
        assertTrue(reponse.body().contains(
                "\"dlt\":{\"details\":{\"enAttente\":0},\"status\":\"UP\"}"), reponse.body());
    }

    @Test
    void laDltEstVideAuDemarrage() throws Exception {
        HttpResponse<String> reponse = appeler("/actuator/health");

        assertTrue(reponse.body().contains("\"enAttente\":0"), reponse.body());
    }

    @Test
    void lesMetriquesDeLaJvmSontExposees() throws Exception {
        HttpResponse<String> reponse = appeler("/actuator/metrics");

        assertEquals(200, reponse.statusCode(), reponse.body());
        assertTrue(reponse.body().contains("jvm.memory.used"), reponse.body());
    }
}