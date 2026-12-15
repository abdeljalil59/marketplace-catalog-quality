package io.github.abdeljalil59.catalogquality.notification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import io.github.abdeljalil59.catalogquality.notification.domain.SignatureWebhook;
import io.github.abdeljalil59.catalogquality.notification.domain.StatutLivraison;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.stream.Collectors;
import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
class NotificationApplicationTest {

    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17");

    @Container
    static final KafkaContainer KAFKA = new KafkaContainer("apache/kafka:4.0.0");

    private static String topic;
    private static ConfigurableApplicationContext application;
    private static JdbcTemplate jdbc;

    @BeforeAll
    static void demarrerLApplication() throws Exception {
        String suffixe = UUID.randomUUID().toString().substring(0, 8);
        topic = "catalog.modeles.v1." + suffixe;
        creerLesTopics(topic, topic + ".DLT");

        application = SpringApplication.run(NotificationApplication.class,
                "--spring.datasource.url=" + POSTGRES.getJdbcUrl(),
                "--spring.datasource.username=" + POSTGRES.getUsername(),
                "--spring.datasource.password=" + POSTGRES.getPassword(),
                "--notification.kafka.bootstrap-servers=" + KAFKA.getBootstrapServers(),
                "--notification.kafka.topic=" + topic,
                "--notification.kafka.group-id=notification-e2e-" + suffixe,
                "--notification.webhooks.intervalle=200");
        jdbc = application.getBean(JdbcTemplate.class);
    }

    @AfterAll
    static void arreterLApplication() {
        if (application != null) {
            application.close();
        }
    }

    @Test
    void unModeleSoumisArriveChezLeVendeurAvecUneSignatureValide() throws Exception {
        String vendeur = "vendeur-" + id();
        String evenementId = "evt-" + id();
        String corps = modeleSoumis(evenementId, "modele-" + id(), vendeur);
        try (Recepteur recepteur = new Recepteur()) {
            abonner(vendeur, recepteur.url(), "secret-" + vendeur);

            publier("cle-" + id(), corps);
            attendre(() -> recepteur.recus.size() == 1, Duration.ofSeconds(30));

            Reception recue = recepteur.recus.get(0);
            assertEquals(corps, recue.corps());
            assertTrue(SignatureWebhook.verifier(
                    "secret-" + vendeur, Long.parseLong(recue.horodatage()), recue.corps(), recue.signature()));
            attendre(() -> estLivree(evenementId), Duration.ofSeconds(30));
        }
    }

    @Test
    void unVariantAjouteSuitLeModeleVersLeMemeVendeur() throws Exception {
        String vendeur = "vendeur-" + id();
        String modeleId = "modele-" + id();
        String modele = modeleSoumis("evt-" + id(), modeleId, vendeur);
        String variant = variantAjoute("evt-" + id(), modeleId);
        try (Recepteur recepteur = new Recepteur()) {
            abonner(vendeur, recepteur.url(), "secret-" + vendeur);

            publier(modeleId, modele);
            publier(modeleId, variant);
            attendre(() -> recepteur.recus.size() == 2, Duration.ofSeconds(30));

            assertEquals(
                    Set.of(modele, variant),
                    recepteur.recus.stream().map(Reception::corps).collect(Collectors.toSet()));
        }
    }

    @Test
    void unVendeurSansAbonnementNeRecoitRien() throws Exception {
        String vendeurSansAbonnement = "vendeur-" + id();
        String vendeurAbonne = "vendeur-" + id();
        String evenementSansAbonnement = "evt-" + id();
        String evenementAbonne = "evt-" + id();
        try (Recepteur recepteur = new Recepteur()) {
            abonner(vendeurAbonne, recepteur.url(), "secret-" + vendeurAbonne);

            publier("a", modeleSoumis(evenementSansAbonnement, "modele-" + id(), vendeurSansAbonnement));
            publier("b", modeleSoumis(evenementAbonne, "modele-" + id(), vendeurAbonne));
            attendre(() -> recepteur.recus.size() == 1, Duration.ofSeconds(30));

            assertNull(livraison(evenementSansAbonnement));
        }
    }

    @Test
    void unEchecChezLeVendeurEstReessayePlusTard() throws Exception {
        String vendeur = "vendeur-" + id();
        String evenementId = "evt-" + id();
        try (Recepteur recepteur = new Recepteur()) {
            recepteur.reponses.add(500);
            abonner(vendeur, recepteur.url(), "secret-" + vendeur);

            publier("cle-" + id(), modeleSoumis(evenementId, "modele-" + id(), vendeur));
            attendre(() -> recepteur.recus.size() == 1, Duration.ofSeconds(30));
            attendre(() -> {
                Map<String, Object> ligne = livraison(evenementId);
                return ligne != null && ((Number) ligne.get("tentatives")).intValue() == 1;
            }, Duration.ofSeconds(30));

            Map<String, Object> ligne = livraison(evenementId);
            assertEquals(StatutLivraison.EN_ATTENTE.name(), ligne.get("statut"));
            assertNotNull(ligne.get("derniere_erreur"));
            assertTrue(jdbc.queryForObject(
                    "SELECT prochaine_tentative > now() FROM livraison WHERE evenement_id = ?",
                    Boolean.class, evenementId));
            assertEquals(1, recepteur.recus.size());
        }
    }

    // ---------- outils du test ----------

    private static String id() {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    private static String modeleSoumis(String evenementId, String modeleId, String vendeur) {
        return "{\"eventId\":\"" + evenementId + "\",\"type\":\"ModeleSoumis\",\"version\":1,"
                + "\"aggregateId\":\"" + modeleId + "\",\"occurredAt\":\"2026-12-15T10:00:00Z\","
                + "\"data\":{\"nom\":\"Perceuse XR\",\"categorie\":\"Outillage\",\"vendeur\":\"" + vendeur + "\","
                + "\"attributs\":{\"marque\":\"Bosch\"},\"axes\":[\"couleur\"]}}";
    }

    private static String variantAjoute(String evenementId, String modeleId) {
        return "{\"eventId\":\"" + evenementId + "\",\"type\":\"VariantAjoute\",\"version\":1,"
                + "\"aggregateId\":\"" + modeleId + "\",\"occurredAt\":\"2026-12-15T10:01:00Z\","
                + "\"data\":{\"valeurs\":{\"couleur\":\"rouge\"}}}";
    }

    private static void abonner(String vendeur, String url, String secret) {
        jdbc.update("INSERT INTO abonnement (vendeur, url, secret) VALUES (?, ?, ?)", vendeur, url, secret);
    }

    private static Map<String, Object> livraison(String evenementId) {
        List<Map<String, Object>> lignes = jdbc.queryForList(
                "SELECT statut, tentatives, derniere_erreur FROM livraison WHERE evenement_id = ?", evenementId);
        return lignes.isEmpty() ? null : lignes.get(0);
    }

    private static boolean estLivree(String evenementId) {
        Map<String, Object> ligne = livraison(evenementId);
        return ligne != null && StatutLivraison.LIVREE.name().equals(ligne.get("statut"));
    }

    private static void creerLesTopics(String... noms) throws Exception {
        Map<String, Object> config = Map.of(
                AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers());
        try (Admin admin = Admin.create(config)) {
            List<NewTopic> topics = java.util.Arrays.stream(noms).map(nom -> new NewTopic(nom, 1, (short) 1)).toList();
            admin.createTopics(topics).all().get(30, TimeUnit.SECONDS);
        }
    }

    private static void publier(String cle, String valeur) throws Exception {
        Map<String, Object> config = Map.of(
                ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers(),
                ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName(),
                ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        try (KafkaProducer<String, String> producteur = new KafkaProducer<>(config)) {
            producteur.send(new ProducerRecord<>(topic, cle, valeur)).get(10, TimeUnit.SECONDS);
        }
    }

    private static void attendre(BooleanSupplier condition, Duration delai) throws InterruptedException {
        long fin = System.nanoTime() + delai.toNanos();
        while (!condition.getAsBoolean()) {
            if (System.nanoTime() > fin) {
                throw new AssertionError("Condition non remplie après " + delai);
            }
            Thread.sleep(100);
        }
    }

    record Reception(String corps, String signature, String horodatage) {
    }

    /** Faux serveur du vendeur : note ce qu'il reçoit, répond 200 (ou le code placé dans `reponses`). */
    static class Recepteur implements AutoCloseable {
        final List<Reception> recus = new CopyOnWriteArrayList<>();
        final Queue<Integer> reponses = new ConcurrentLinkedQueue<>();
        private final HttpServer serveur;

        Recepteur() throws IOException {
            serveur = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            serveur.createContext("/webhook", echange -> {
                String corps = new String(echange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                recus.add(new Reception(
                        corps,
                        echange.getRequestHeaders().getFirst("X-Webhook-Signature"),
                        echange.getRequestHeaders().getFirst("X-Webhook-Timestamp")));
                Integer code = reponses.poll();
                echange.sendResponseHeaders(code == null ? 200 : code, -1);
                echange.close();
            });
            serveur.start();
        }

        String url() {
            return "http://127.0.0.1:" + serveur.getAddress().getPort() + "/webhook";
        }

        @Override
        public void close() {
            serveur.stop(0);
        }
    }
}