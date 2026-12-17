package io.github.abdeljalil59.catalogquality.reporting;

import com.google.cloud.bigquery.BigQuery;
import com.google.cloud.bigquery.TableId;
import io.github.abdeljalil59.catalogquality.reporting.application.port.in.ConsulterStatistiques;
import io.github.abdeljalil59.catalogquality.reporting.domain.StatistiquesCatalogue;
import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.testcontainers.gcloud.BigQueryEmulatorContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers
class ReportingApplicationTest {

    private static final String DATASET = "reporting";

    @Container
    static final KafkaContainer KAFKA = new KafkaContainer("apache/kafka:4.0.0");

    @Container
    static final BigQueryEmulatorContainer BIGQUERY =
            new BigQueryEmulatorContainer("ghcr.io/goccy/bigquery-emulator:0.6.5");

    private static String topic;
    private static String topicMorts;
    private static String table;
    private static ConfigurableApplicationContext application;

    @BeforeAll
    static void demarrerLApplication() throws Exception {
        String suffixe = UUID.randomUUID().toString().substring(0, 8);
        topic = "catalog.modeles.v1." + suffixe;
        topicMorts = topic + ".DLT";
        table = "evenements_" + suffixe;
        creerLesTopics(topic, topicMorts);

        application = SpringApplication.run(ReportingApplication.class,
                "--reporting.bigquery.project=" + BIGQUERY.getProjectId(),
                "--reporting.bigquery.endpoint=" + BIGQUERY.getEmulatorHttpEndpoint(),
                "--reporting.bigquery.dataset=" + DATASET,
                "--reporting.bigquery.table=" + table,
                "--reporting.kafka.bootstrap-servers=" + KAFKA.getBootstrapServers(),
                "--reporting.kafka.topic=" + topic,
                "--reporting.kafka.group-id=reporting-e2e-" + suffixe);
    }

    @AfterAll
    static void arreterLApplication() {
        if (application != null) {
            application.close();
        }
    }

    @Test
    void lApplicationDemarreEtCreeLaTable() {
        BigQuery bigQuery = application.getBean(BigQuery.class);

        assertNotNull(bigQuery.getTable(TableId.of(DATASET, table)));
    }

    @Test
    void unModeleEtUnVariantPublisSurKafkaApparaissentDansLesStatistiques() throws Exception {
        String modeleId = UUID.randomUUID().toString();

        publier(modeleId, modeleSoumis(UUID.randomUUID().toString(), modeleId, "Outillage"));
        publier(modeleId, variantAjoute(UUID.randomUUID().toString(), modeleId));

        attendre(() -> {
            StatistiquesCatalogue statistiques = statistiques();
            return statistiques.modelesParCategorie().getOrDefault("Outillage", 0L) == 1L
                    && statistiques.variants() >= 1;
        }, Duration.ofSeconds(60));
        assertEquals(List.of(), lireLaDlt(Duration.ofSeconds(3)));
    }

    @Test
    void unEvenementPublieDeuxFoisNEstCompteQuUneFois() throws Exception {
        String modeleId = UUID.randomUUID().toString();
        String evenementId = UUID.randomUUID().toString();

        publier(modeleId, modeleSoumis(evenementId, modeleId, "Jardin"));
        publier(modeleId, modeleSoumis(evenementId, modeleId, "Jardin"));

        attendre(() -> statistiques().modelesParCategorie().getOrDefault("Jardin", 0L) >= 1L,
                Duration.ofSeconds(60));
        Thread.sleep(3_000);
        assertEquals(1L, statistiques().modelesParCategorie().get("Jardin"));
        assertTrue(lireLaDlt(Duration.ofSeconds(3)).isEmpty());
    }

    // ---------- outils du test ----------

    private static StatistiquesCatalogue statistiques() {
        return application.getBean(ConsulterStatistiques.class).executer();
    }

    private static String modeleSoumis(String evenementId, String modeleId, String categorie) {
        return "{\"eventId\":\"" + evenementId + "\",\"type\":\"ModeleSoumis\",\"version\":1,"
                + "\"aggregateId\":\"" + modeleId + "\",\"occurredAt\":\"2026-12-17T10:00:00Z\","
                + "\"data\":{\"nom\":\"Produit\",\"categorie\":\"" + categorie + "\",\"vendeur\":\"vendeur-1\","
                + "\"attributs\":{\"marque\":\"Bosch\"},\"axes\":[\"couleur\"]}}";
    }

    private static String variantAjoute(String evenementId, String modeleId) {
        return "{\"eventId\":\"" + evenementId + "\",\"type\":\"VariantAjoute\",\"version\":1,"
                + "\"aggregateId\":\"" + modeleId + "\",\"occurredAt\":\"2026-12-17T10:05:00Z\","
                + "\"data\":{\"valeurs\":{\"couleur\":\"rouge\"}}}";
    }

    private static void creerLesTopics(String... noms) throws Exception {
        Map<String, Object> config = Map.of(
                AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers());
        try (Admin admin = Admin.create(config)) {
            List<NewTopic> topics = Arrays.stream(noms)
                    .map(nom -> new NewTopic(nom, 1, (short) 1)).toList();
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

    private static List<String> lireLaDlt(Duration duree) {
        Map<String, Object> config = Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers(),
                ConsumerConfig.GROUP_ID_CONFIG, "lecteur-dlt-" + UUID.randomUUID(),
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest",
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName(),
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        List<String> valeurs = new ArrayList<>();
        try (KafkaConsumer<String, String> lecteur = new KafkaConsumer<>(config)) {
            lecteur.subscribe(List.of(topicMorts));
            long fin = System.nanoTime() + duree.toNanos();
            while (System.nanoTime() < fin) {
                for (ConsumerRecord<String, String> enregistrement : lecteur.poll(Duration.ofMillis(500))) {
                    valeurs.add(enregistrement.value());
                }
            }
        }
        return valeurs;
    }

    private static void attendre(BooleanSupplier condition, Duration delai) throws InterruptedException {
        long fin = System.nanoTime() + delai.toNanos();
        while (!condition.getAsBoolean()) {
            if (System.nanoTime() > fin) {
                throw new AssertionError("Condition non remplie apres " + delai);
            }
            Thread.sleep(200);
        }
    }
}