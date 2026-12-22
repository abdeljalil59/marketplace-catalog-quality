package io.github.abdeljalil59.catalogquality.catalog.infrastructure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.mongodb.MongoDBContainer;

@Testcontainers
class SanteApplicationTest {

    @Container
    static KafkaContainer kafka = new KafkaContainer("apache/kafka:4.0.0");

    @Container
    static MongoDBContainer mongo = new MongoDBContainer("mongo:8.0").withReplicaSet();

    private static ConfigurableApplicationContext application;
    private static String adresse;

    @BeforeAll
    static void demarrer() {
        application = SpringApplication.run(CatalogServiceApplication.class,
                "--server.port=0",
                "--spring.mongodb.uri=" + mongo.getConnectionString(),
                "--spring.mongodb.database=catalog_sante",
                "--catalog.kafka.bootstrap-servers=" + kafka.getBootstrapServers(),
                "--catalog.kafka.topic=test-sante");
        adresse = "http://localhost:" + application.getEnvironment().getProperty("local.server.port");
    }

    @AfterAll
    static void arreter() {
        if (application != null) {
            application.close();
        }
    }

    private static HttpResponse<String> lire(String chemin) throws Exception {
        HttpRequest requete = HttpRequest.newBuilder(URI.create(adresse + chemin)).GET().build();
        return HttpClient.newHttpClient().send(requete, HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void la_sante_est_up_et_indique_le_nombre_de_noeuds_kafka() throws Exception {
        HttpResponse<String> reponse = lire("/actuator/health");

        assertEquals(200, reponse.statusCode());
        assertTrue(reponse.body().contains("\"kafka\":{\"details\":{\"noeuds\":1},\"status\":\"UP\"}"),
                reponse.body());
    }

    @Test
    void la_sante_contient_mongodb_fourni_par_spring_boot() throws Exception {
        HttpResponse<String> reponse = lire("/actuator/health");

        assertTrue(reponse.body().contains("\"mongo\":{"), reponse.body());
    }

    @Test
    void les_metriques_sont_exposees() throws Exception {
        HttpResponse<String> reponse = lire("/actuator/metrics");

        assertEquals(200, reponse.statusCode());
        assertTrue(reponse.body().contains("jvm.memory.used"), reponse.body());
    }
}